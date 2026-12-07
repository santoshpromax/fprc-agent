package com.fprc.agent.model;



//one single stock or bond position
public record PortfolioHolding(
		String ticker,
		String assetClass,
		int shares,
		double marketValueUsd,
		double beta,
		double dailyVolatilityPct) {

}
