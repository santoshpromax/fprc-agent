package com.fprc.agent.service;

import java.time.Instant;
import java.util.Collections;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Service;

import com.fprc.agent.model.AuditEvent;

@Service
public class AuditEventPublisher {

	
	private final List<AuditEvent> auditLog = new CopyOnWriteArrayList<>();
	
	public AuditEvent publish(String actorId, String eventType, String component, String details) {
        AuditEvent event = new AuditEvent(
                UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                Instant.now(),
                actorId != null ? actorId : "SYSTEM",
                eventType,
                component,
                details
        );
        auditLog.add(event);
        System.out.println(String.format(">> [KAFKA-AUDIT] traceId=%s | actor=%s | type=%s | %s -> %s",
                event.traceId(), event.actorId(), event.eventType(), event.component(), event.details()));
        
        return event;
        
        
        }
	public List<AuditEvent> getAllEvents() {
        return Collections.unmodifiableList(auditLog);
    }}