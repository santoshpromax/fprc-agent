package com.fprc.agent.model;

import java.util.List;



//full portfolio of client + AUM calculation
public record PortfolioAccount(
		String portfolioId,
		String mandateType,
		boolean esgRestricted,
		double cashReserveUsd,
		List<PortfolioHolding> holdings
		) {

	public double totalAumUsd()
	{
		double holdingTotal= holdings.stream().mapToDouble(PortfolioHolding::marketValueUsd).sum();
		return holdingTotal+cashReserveUsd;
	}
}
