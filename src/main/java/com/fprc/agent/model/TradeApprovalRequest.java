package com.fprc.agent.model;

import java.time.Instant;

public record TradeApprovalRequest(
		
		String approvalId,
        String portfolioId,
        String action,
        String ticker,
        double amountUsd,
        String rationale,
        String status,
        Instant createdAt,
        String reviewedBy
		) {

}
