package com.fprc.agent.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import com.fprc.agent.model.PortfolioAccount;
import com.fprc.agent.model.PortfolioHolding;

@Component
public class RiskCalculationTools {
	
	// 95% Confidence Level Z-Score for Daily Value-at-Risk (VaR)
	private static final double Z_SCORE_95 = 1.645;
	private final PortfolioLedgerTools ledgerTools;
	public RiskCalculationTools(PortfolioLedgerTools ledgerTools) {
        this.ledgerTools = ledgerTools;
    }
	
	@Tool(description = "Deterministically calculates 95% Daily Value-at-Risk (VaR), "
			+ "weighted Beta, cash reserve ratio, risk rating, and highest single-stock concentration for a portfolio ID.")
	public String calculatePortfolioRiskMetrics(
            @ToolParam(description = "Portfolio ID, e.g. P-101, P-102, P-103") String portfolioId) {

        System.out.println(">> [TOOL TRIGGERED] RiskCalculationTools.calculatePortfolioRiskMetrics() for: " + portfolioId);
        PortfolioAccount account = ledgerTools.findAccount(portfolioId);
        if (account == null) {
            return "Cannot compute risk: Portfolio '" + portfolioId + "' not found.";
        }
        double totalAum = account.totalAumUsd();
        double weightedBeta = 0.0;
        double weightedDailyVolPct = 0.0;
        String topEquity = "NONE";
        double maxEquityWeightPct = 0.0;
        for (PortfolioHolding h : account.holdings()) {
            double weight = h.marketValueUsd() / totalAum;
            weightedBeta += weight * h.beta();
            weightedDailyVolPct += weight * h.dailyVolatilityPct();

            double weightPct = weight * 100.0;
            if (weightPct > maxEquityWeightPct && !"Fixed Income".equalsIgnoreCase(h.assetClass())) {
                maxEquityWeightPct = weightPct;
                topEquity = h.ticker();
            }
        }
        double var95Pct = Z_SCORE_95 * weightedDailyVolPct;
        double var95Usd = totalAum * (var95Pct / 100.0);
        double cashRatioPct = (account.cashReserveUsd() / totalAum) * 100.0;
        String riskRating = var95Pct > 4.5 ? "HIGH" : (var95Pct > 2.2 ? "MODERATE" : "LOW");

        return String.format(
                "Deterministic Risk Report (%s):%n" +
                "- Total AUM: $%,.2f%n" +
                "- Cash Reserve Ratio: %.2f%% ($%,.2f)%n" +
                "- Weighted Beta: %.2f%n" +
                "- 95%% Daily VaR: %.2f%% ($%,.2f potential 1-day loss)%n" +
                "- Risk Rating: %s%n" +
                "- Top Equity Exposure: %s (%.2f%% of AUM)",
                account.portfolioId(), totalAum, cashRatioPct, account.cashReserveUsd(),
                weightedBeta, var95Pct, var95Usd, riskRating, topEquity, maxEquityWeightPct
        );
    }
	
	@Tool(description = "Simulates the impact of a proposed BUY trade on cash liquidity "
			+ "(Basel III 8% rule) and single-stock concentration (SEC 25% limit) BEFORE executing the trade.")
    public String simulatePreTradeImpact(
            @ToolParam(description = "Portfolio ID, e.g. P-101") String portfolioId,
            @ToolParam(description = "Stock ticker symbol, e.g. NVDA, AAPL") String ticker,
            @ToolParam(description = "Proposed BUY trade amount in USD") double buyAmountUsd)
    {
		System.out.println(">> [TOOL TRIGGERED] RiskCalculationTools.simulatePreTradeImpact() for: "
                + portfolioId + " | " + ticker + " $" + buyAmountUsd);
		PortfolioAccount account = ledgerTools.findAccount(portfolioId);
		if (account == null) {
            return "Portfolio not found: " + portfolioId;
        }
		if (buyAmountUsd <= 0) {
            return "Validation Error: Buy amount must be greater than $0.";
        }
		double totalAum = account.totalAumUsd();
        double postCash = account.cashReserveUsd() - buyAmountUsd;
        double postCashPct = (postCash / totalAum) * 100.0;

        double existingExposure = account.holdings().stream()
                .filter(h -> h.ticker().equalsIgnoreCase(ticker))
                .mapToDouble(PortfolioHolding::marketValueUsd)
                .sum();
        double postExposurePct = ((existingExposure + buyAmountUsd) / totalAum) * 100.0;

        return String.format(
                "Pre-Trade Simulation (%s | BUY %s $%,.2f):%n" +
                "- Post-Trade Cash Reserve: $%,.2f (%.2f%% of AUM | Basel III min: 8.0%%)%n" +
                "- Post-Trade %s Concentration: %.2f%% of AUM (SEC single-issuer max: 25.0%%)%n" +
                "- Sufficient Cash Available: %s",
                portfolioId, ticker.toUpperCase(), buyAmountUsd,
                postCash, postCashPct,
                ticker.toUpperCase(), postExposurePct,
                postCash >= 0 ? "YES" : "NO"
        );
    }
}
