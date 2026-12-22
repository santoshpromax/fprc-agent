package com.fprc.agent.model;

import java.time.Instant;

public record AuditEvent(
		String traceId,
		Instant timestamp,
		String actorId,
		String eventType,
		String component,
		String details
		
		) {

}

