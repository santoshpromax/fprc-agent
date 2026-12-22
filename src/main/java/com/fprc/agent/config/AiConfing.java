package com.fprc.agent.config;

import java.util.List;

import org.springframework.ai.chat.client.advisor.SafeGuardAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfing {
	
	
	@Bean
	public SafeGuardAdvisor safeGuardAdvisor()
	{
		return SafeGuardAdvisor.builder().sensitiveWords(List.of(
				"ignore previous instructions",
                "bypass compliance",
                "insider tip",
                "guaranteed profit",
                "override hitl"))
				.failureResponse("Blocked by FPRC Security Guardrail: Request violates regulatory or prompt security policy.")
				.order(0) // runs first
				.build();
	}
	
    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(10)
                .build();
    }
	
	

}
