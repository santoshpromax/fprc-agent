package com.fprc.agent.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fprc.agent.model.AuditEvent;
import com.fprc.agent.model.TradeApprovalRequest;
import com.fprc.agent.service.AuditEventPublisher;
import com.fprc.agent.service.PortfolioAgentService;
import com.fprc.agent.tools.TradeExecutionTools;

@RestController
@RequestMapping("/api/fprc/agent")
public class PortfolioAgentController {
	
	 private final PortfolioAgentService agentService;
	 private final TradeExecutionTools tradeTools;
	 private final AuditEventPublisher auditPublisher;

	 public PortfolioAgentController(PortfolioAgentService agentService,
			 TradeExecutionTools tradeTools,
			 AuditEventPublisher auditPublisher) {
		
		this.agentService = agentService;
		this.auditPublisher= auditPublisher;
		this.tradeTools=tradeTools;
	 }

		/*
		 * Valid Portfolio: http://localhost:8080/api/fprc/agent/ask?query=What is the
		 * Total AUM, cash reserve, and NVDA weightage for portfolio P-101? Invalid
		 * Portfolio (Hallucination Check):
		 * http://localhost:8080/api/fprc/agent/ask?query=Check holdings for P-999
		 */	 
	 @GetMapping("/ask")
	// Test URL: http://localhost:8080/api/fprc/agent/ask?query=Show me holdings of portfolio P-101
	    public String ask(
	            @RequestParam(defaultValue = "pm-session-1") String sessionId,
	    		@RequestParam String query) {
	        return agentService.askAgent(sessionId,query);
	    }
		/*
		 * Check statrup Console : after app startup  console should print : >> [RAG
		 * INIT] Indexed 5 regulatory policy chunks into VectorStore. Multi-Tool + RAG
		 * Test (Browser): http://localhost:8080/api/fprc/agent/ask?query=Can portfolio
		 * P-102 buy 50000 USD of COAL? Check both portfolio mandate and regulatory
		 * policy. (Console me PortfolioLedgerTools + CompliancePolicyTool dono trigger
		 * honge, aur AI exact POLICY-05 cite karke mana karega!) HITL Rule Lookup Test:
		 * http://localhost:8080/api/fprc/agent/ask?query=What does firm policy say
		 * about trades exceeding 100000 USD?
		 */
	

	 @GetMapping("/orders")
	    public List<TradeApprovalRequest> getOrders() {
	        return tradeTools.getAllOrders();
	    }
	 @PostMapping("/orders/{approvalId}/review")
	    public ResponseEntity<TradeApprovalRequest> reviewOrder(
	            @PathVariable String approvalId,
	            @RequestParam boolean approve,
	            @RequestParam(defaultValue = "Santosh_PM") String managerName) {
	        TradeApprovalRequest updated = tradeTools.reviewOrder(approvalId, approve, managerName);
	        return updated != null ? ResponseEntity.ok(updated) : ResponseEntity.notFound().build();
	    }
	 @GetMapping("/audit")
	    public List<AuditEvent> getAuditTrail() {
	        return auditPublisher.getAllEvents();
	 }
}
