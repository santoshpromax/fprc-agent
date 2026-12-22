package com.fprc.agent.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SafeGuardAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;

import com.fprc.agent.advisor.PiiAndComplianceGuardrailAdvisor;
import com.fprc.agent.tools.CompliancePolicyTool;
import com.fprc.agent.tools.PortfolioLedgerTools;
import com.fprc.agent.tools.RiskCalculationTools;
import com.fprc.agent.tools.TradeExecutionTools;

@Service
public class PortfolioAgentService {
	
	private final ChatClient chatClient;
	private final PortfolioLedgerTools portfolioLedgerTools;
	private final RiskCalculationTools riskTools;
	private final CompliancePolicyTool compliancePolicyTool;
	private final ChatMemory chatMemory;
	private final TradeExecutionTools tradeExecutionTool;
	private final AuditEventPublisher auditEventpublisher;
	public PortfolioAgentService(ChatClient.Builder chatClient, PortfolioLedgerTools portfolioLedgerTools, 
			RiskCalculationTools riskTools,SafeGuardAdvisor safeGuardAdvisor,
			CompliancePolicyTool compliancePolicyTool,
            PiiAndComplianceGuardrailAdvisor piiGuardrailAdvisor,
            ChatMemory chatMemory, TradeExecutionTools tradeExecutionTool,
            AuditEventPublisher auditEventpublisher
            ) {
		
		this.chatClient = chatClient
				.defaultSystem("""
                        You are FPRC-Agent, an Autonomous Portfolio Risk & Compliance Engine.
                        Always invoke your Java @Tool methods to fetch holdings, compute VaR, or simulate trades.
                        Never perform mental financial math; always rely on RiskCalculationTools output.
                        If placeholder tags like [PAN_1], [ACC_1], or [EMAIL_1] 
                        appear in the prompt, preserve those exact tags in your reply so the security advisor can restore them.
                        """)
				.defaultAdvisors(safeGuardAdvisor, piiGuardrailAdvisor,
						MessageChatMemoryAdvisor.builder(chatMemory).build()) // <-- Guardrails Plugged In!
				.build();
		this.portfolioLedgerTools = portfolioLedgerTools;
		this.riskTools=riskTools;
		this.compliancePolicyTool=compliancePolicyTool;
		this.chatMemory= chatMemory;
		this.tradeExecutionTool= tradeExecutionTool;
		this.auditEventpublisher= auditEventpublisher;
	}
	
	 public String askAgent(String sessionId,String query) {
		 auditEventpublisher.publish(sessionId, "AGENT_QUERY", "PortfolioAgentService", "Query started");
	        return chatClient.prompt()
	                .user(query)
	                .advisors(a->a.param("chat_memory_conversation_id", sessionId))
	                .tools(portfolioLedgerTools, riskTools,
	                		compliancePolicyTool,tradeExecutionTool)
	                .call()
	                .content();
	    }

}
