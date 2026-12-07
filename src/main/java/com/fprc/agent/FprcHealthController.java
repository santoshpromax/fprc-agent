package com.fprc.agent;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api/fprc")
public class FprcHealthController {
	
	private final ChatClient chatClient;
	
	public FprcHealthController(ChatClient.Builder builder)
	{
		this.chatClient=builder
				.defaultSystem("You are FPRC-agent , an institutional portfolio risk & compliance Assistant.")
				.build();
	}
	
	@GetMapping("/ping")
	public String ping(@RequestParam(defaultValue = "Confirm you are online and ready for portfolio risk checks.") String message)
	{
		return chatClient.prompt()
				.user(message)
				.call()
				.content();
		
	}

}
