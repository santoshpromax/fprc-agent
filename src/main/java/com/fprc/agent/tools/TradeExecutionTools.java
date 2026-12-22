package com.fprc.agent.tools;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import com.fprc.agent.model.PortfolioAccount;
import com.fprc.agent.model.PortfolioHolding;
import com.fprc.agent.model.TradeApprovalRequest;
import com.fprc.agent.service.AuditEventPublisher;

@Component
public class TradeExecutionTools {

    private static final double HITL_THRESHOLD_USD = 100_000.0;
    private static final double MAX_CONCENTRATION_PCT = 25.0;
    private static final double MIN_CASH_BUFFER_PCT = 8.0;
    private static final Set<String> ESG_RESTRICTED_TICKERS = Set.of("COAL", "BTU", "MO", "PM", "LMT");

    private final PortfolioLedgerTools ledgerTools;
    private final AuditEventPublisher auditPublisher;
    private final Map<String, TradeApprovalRequest> orderBook = new ConcurrentHashMap<>();

    public TradeExecutionTools(PortfolioLedgerTools ledgerTools, AuditEventPublisher auditPublisher) {
        this.ledgerTools = ledgerTools;
        this.auditPublisher = auditPublisher;
    }

    @Tool(description = "Submits a BUY or SELL trade order after enforcing ESG, "
    		+ "Basel III 8% cash liquidity, and SEC 25% concentration checks. "
    		+ "Orders over $100,000 USD trigger PENDING_MANAGER_APPROVAL for HITL sign-off.")
    public String submitPreTradeOrder(
            @ToolParam(description = "Portfolio ID, e.g. P-101") String portfolioId,
            @ToolParam(description = "Trade action: BUY or SELL") String action,
            @ToolParam(description = "Ticker symbol, e.g. NVDA, AAPL, COAL") String ticker,
            @ToolParam(description = "Order notional value in USD") double amountUsd,
            @ToolParam(description = "Short compliance rationale for audit trail") String rationale) {

        System.out.println(">> [TOOL TRIGGERED] TradeExecutionTools.submitPreTradeOrder() -> "
                + action + " " + ticker + " $" + amountUsd + " on " + portfolioId);

        PortfolioAccount account = ledgerTools.findAccount(portfolioId);
        if (account == null) return "REJECTED: Portfolio '" + portfolioId + "' not found.";
        if (amountUsd <= 0) return "REJECTED: Amount must be positive.";

        String upperTicker = ticker.trim().toUpperCase();
        String upperAction = action.trim().toUpperCase();

        if ("BUY".equals(upperAction)) {
            if (account.esgRestricted() && ESG_RESTRICTED_TICKERS.contains(upperTicker)) {
                auditPublisher.publish("COMPLIANCE-GATE", "TRADE_REJECTED", "TradeExecutionTools",
                        "POLICY-05 ESG block: " + upperTicker + " on " + portfolioId);
                return "REJECTED [POLICY-05 ESG Violation]: Portfolio " + portfolioId + " cannot buy " + upperTicker;
            }

            double totalAum = account.totalAumUsd();
            double postCashPct = ((account.cashReserveUsd() - amountUsd) / totalAum) * 100.0;
            if (postCashPct < MIN_CASH_BUFFER_PCT) {
                auditPublisher.publish("COMPLIANCE-GATE", "TRADE_REJECTED", "TradeExecutionTools",
                        String.format("POLICY-02 Liquidity block on %s: Post-cash %.2f%% < 8%%", portfolioId, postCashPct));
                return String.format("REJECTED [POLICY-02 Basel III]: Post-trade cash %.2f%% falls below 8.0%% floor.", postCashPct);
            }

            double existing = account.holdings().stream()
                    .filter(h -> h.ticker().equalsIgnoreCase(upperTicker))
                    .mapToDouble(PortfolioHolding::marketValueUsd)
                    .sum();
            double postConcPct = ((existing + amountUsd) / totalAum) * 100.0;
            if (postConcPct > MAX_CONCENTRATION_PCT) {
                auditPublisher.publish("COMPLIANCE-GATE", "TRADE_REJECTED", "TradeExecutionTools",
                        String.format("POLICY-01 SEC block on %s: %s exposure %.2f%% > 25%%", portfolioId, upperTicker, postConcPct));
                return String.format("REJECTED [POLICY-01 SEC Concentration]: %s exposure reaches %.2f%% (max 25.0%%).", upperTicker, postConcPct);
            }
        }

        String approvalId = "APR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        boolean needsHitl = amountUsd > HITL_THRESHOLD_USD;
        String status = needsHitl ? "PENDING_MANAGER_APPROVAL" : "AUTO_EXECUTED";

        TradeApprovalRequest req = new TradeApprovalRequest(
                approvalId, account.portfolioId(), upperAction, upperTicker, amountUsd,
                rationale, status, Instant.now(), needsHitl ? "AWAITING_PM_SIGN_OFF" : "AUTO_ENGINE"
        );
        orderBook.put(approvalId, req);

        auditPublisher.publish("AI-AGENT", needsHitl ? "HITL_TRIGGERED" : "TRADE_EXECUTED", "TradeExecutionTools",
                String.format("Order %s | %s %s $%,.2f | Status=%s", approvalId, upperAction, upperTicker, amountUsd, status));

        if (needsHitl) {
            return String.format(
                    "HITL GATE TRIGGERED [POLICY-03]: Order %s (%s %s $%,.2f on %s) is now PENDING_MANAGER_APPROVAL because it exceeds $100,000. Approve via POST /api/fprc/orders/%s/review?approve=true",
                    approvalId, upperAction, upperTicker, amountUsd, portfolioId, approvalId
            );
        }
        return String.format("AUTO-EXECUTED: Order %s (%s %s $%,.2f on %s) completed.", approvalId, upperAction, upperTicker, amountUsd, portfolioId);
    }

    public List<TradeApprovalRequest> getAllOrders() {
        return new ArrayList<>(orderBook.values());
    }

    public TradeApprovalRequest reviewOrder(String approvalId, boolean approve, String managerName) {
        TradeApprovalRequest existing = orderBook.get(approvalId);
        if (existing == null) return null;

        String newStatus = approve ? "APPROVED_AND_EXECUTED" : "REJECTED_BY_MANAGER";
        TradeApprovalRequest updated = new TradeApprovalRequest(
                existing.approvalId(), existing.portfolioId(), existing.action(), existing.ticker(),
                existing.amountUsd(), existing.rationale(), newStatus, existing.createdAt(), managerName
        );
        orderBook.put(approvalId, updated);
        auditPublisher.publish(managerName, "HITL_MANAGER_DECISION", "TradeExecutionTools",
                approvalId + " -> " + newStatus);
        return updated;
    }
}