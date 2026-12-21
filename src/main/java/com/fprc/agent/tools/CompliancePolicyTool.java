package com.fprc.agent.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import com.fprc.agent.service.ComplianceRagService;

@Component
public class CompliancePolicyTool {
	
	private final ComplianceRagService ragService;

    public CompliancePolicyTool(ComplianceRagService ragService) {
        this.ragService = ragService;
    }
    
    @Tool(description = "Searches official SEC concentration, Basel III liquidity, HITL approval, VaR threshold, and ESG exclusion rules from the compliance vector store.")
    public String lookupRegulatoryComplianceRules(
            @ToolParam(description = "Compliance topic or rule query, e.g. 'ESG restricted', 'HITL approval 100000', 'single-issuer concentration'") String topic) {

        System.out.println(">> [TOOL TRIGGERED] CompliancePolicyTool.lookupRegulatoryComplianceRules() for: " + topic);
        return ragService.searchComplianceRules(topic);
    }
    
    

}
