package com.fprc.agent.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SafeGuardAdvisor;
import org.springframework.stereotype.Service;

import com.fprc.agent.advisor.PiiAndComplianceGuardrailAdvisor;
import com.fprc.agent.tools.CompliancePolicyTool;
import com.fprc.agent.tools.PortfolioLedgerTools;
import com.fprc.agent.tools.RiskCalculationTools;

@Service
public class PortfolioAgentService {
	
	private final ChatClient chatClient;
	private final PortfolioLedgerTools portfolioLedgerTools;
	private final RiskCalculationTools riskTools;
	private final CompliancePolicyTool compliancePolicyTool;
	public PortfolioAgentService(ChatClient.Builder chatClient, PortfolioLedgerTools portfolioLedgerTools, 
			RiskCalculationTools riskTools,SafeGuardAdvisor safeGuardAdvisor,
			CompliancePolicyTool compliancePolicyTool,
            PiiAndComplianceGuardrailAdvisor piiGuardrailAdvisor) {
		
		this.chatClient = chatClient
				.defaultSystem("""
                        You are FPRC-Agent, an Autonomous Portfolio Risk & Compliance Engine.
                        Always invoke your Java @Tool methods to fetch holdings, compute VaR, or simulate trades.
                        Never perform mental financial math; always rely on RiskCalculationTools output.
                        If placeholder tags like [PAN_1], [ACC_1], or [EMAIL_1] 
                        appear in the prompt, preserve those exact tags in your reply so the security advisor can restore them.
                        """)
				.defaultAdvisors(safeGuardAdvisor, piiGuardrailAdvisor) // <-- Guardrails Plugged In!
				.build();
		this.portfolioLedgerTools = portfolioLedgerTools;
		this.riskTools=riskTools;
		this.compliancePolicyTool=compliancePolicyTool;
	}
	
	 public String askAgent(String query) {
	        return chatClient.prompt()
	                .user(query)
	                .tools(portfolioLedgerTools, riskTools, compliancePolicyTool)
	                .call()
	                .content();
	    }

}
