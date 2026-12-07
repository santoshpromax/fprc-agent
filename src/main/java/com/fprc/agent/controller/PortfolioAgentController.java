package com.fprc.agent.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fprc.agent.service.PortfolioAgentService;

@RestController
@RequestMapping("/api/fprc/agent")
public class PortfolioAgentController {
	
	 private final PortfolioAgentService agentService;

	 public PortfolioAgentController(PortfolioAgentService agentService) {
		
		this.agentService = agentService;
	 }

		/*
		 * Valid Portfolio: http://localhost:8080/api/fprc/agent/ask?query=What is the
		 * Total AUM, cash reserve, and NVDA weightage for portfolio P-101? Invalid
		 * Portfolio (Hallucination Check):
		 * http://localhost:8080/api/fprc/agent/ask?query=Check holdings for P-999
		 */	 
	 @GetMapping("/ask")
	// Test URL: http://localhost:8080/api/fprc/agent/ask?query=Show me holdings of portfolio P-101
	    public String ask(@RequestParam String query) {
	        return agentService.askAgent(query);
	    }
	 
	
	

}
