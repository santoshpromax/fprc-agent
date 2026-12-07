package com.fprc.agent.tools;

import java.util.List;
import java.util.Map;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import com.fprc.agent.model.PortfolioAccount;
import com.fprc.agent.model.PortfolioHolding;

@Component
public class PortfolioLedgerTools {
	
	// Mock Institutional Ledger Database (P-101, P-102, P-103)
	private final Map<String, PortfolioAccount> ledgerDb= Map.of(
			
			"P-101", new PortfolioAccount( "P-101", "Balanced Growth", false, 350_000.0,
					List.of(
                            new PortfolioHolding("AAPL", "Equities", 1500, 320_000.0, 1.18, 1.65),
                            new PortfolioHolding("MSFT", "Equities", 800, 340_000.0, 1.05, 1.45),
                            new PortfolioHolding("NVDA", "Equities", 1200, 180_000.0, 1.75, 2.90),
                            new PortfolioHolding("UST-10Y", "Fixed Income", 2500, 250_000.0, 0.15, 0.40)
                    )
							),
					
					"P-102", new PortfolioAccount("P-102", "ESG Institutional Mandate", true, 200_000.0,
							List.of(new PortfolioHolding("MSFT", "Equities", 1000, 420_000.0, 1.02, 1.40),
		                            new PortfolioHolding("ICLN", "Clean Energy ETF", 5000, 280_000.0, 1.15, 1.95),
		                            new PortfolioHolding("GREEN-BOND", "Fixed Income", 3000, 300_000.0, 0.10, 0.35)
									
									)),
					"P-103", new PortfolioAccount(
							"P-103", "Conservative Income", false, 120_000.0,
							List.of(
		                            new PortfolioHolding("JNJ", "Equities", 1200, 190_000.0, 0.65, 0.95),
		                            new PortfolioHolding("UST-10Y", "Fixed Income", 6000, 600_000.0, 0.12, 0.35),
		                            new PortfolioHolding("CORP-AAA", "Fixed Income", 2500, 250_000.0, 0.22, 0.50)
		                    )
									)
							
			);
	
	// Helper method (later RiskCalculationTools and TradeTools reuse this method!)
			public PortfolioAccount findAccount(String portfolioId)
			
			{
				if (portfolioId==null)
				{
					return null;
			}
			return ledgerDb.get(portfolioId.trim().toUpperCase());
			
					
			}
			
			
			@Tool(description = "Fetches live holdings, cash reserves, ESG restrictions, and Total AUM for an institutional portfolio ID like P-101, P-102, or P-103.")
			public String getPortfolioHoldings(@ToolParam(description = "Portfolio ID, e.g. P-101, P-102, P-103") String portfolioId)
			{
				
				System.out.println(">> [TOOL TRIGGERED] PortfolioLedgerTools.getPortfolioHoldings() called for: " + portfolioId);
				PortfolioAccount account = findAccount(portfolioId);
				if (account == null) {
		            return "Portfolio ID '" + portfolioId + "' not found. Available: P-101, P-102, P-103.";
		        }
				StringBuilder sb = new StringBuilder();
				sb.append(String.format("Portfolio: %s | Mandate: %s | ESG Restricted: %s | Cash: $%,.2f | Total AUM: $%,.2f%nHoldings:%n",
		                account.portfolioId(), account.mandateType(), account.esgRestricted(),
		                account.cashReserveUsd(), account.totalAumUsd()));
			     for (PortfolioHolding h : account.holdings()) {
			            double weightPct = (h.marketValueUsd() / account.totalAumUsd()) * 100.0;
			            sb.append(String.format("- %s (%s): %d shares | Value: $%,.2f (%.2f%% of AUM) | Beta: %.2f | Daily Vol: %.2f%%%n",
			                    h.ticker(), h.assetClass(), h.shares(), h.marketValueUsd(), weightPct, h.beta(), h.dailyVolatilityPct()));
			        }
			        return sb.toString();
				
				
			}
}
