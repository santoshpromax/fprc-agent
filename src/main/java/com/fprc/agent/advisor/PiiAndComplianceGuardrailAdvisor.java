package com.fprc.agent.advisor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.AdvisorChain;
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Component;

@Component
public class PiiAndComplianceGuardrailAdvisor implements BaseAdvisor {
	
	private static final String PII_CONTEXT_KEY = "PII_TOKEN_MAP";

    private static final Pattern PAN_PATTERN = Pattern.compile("\\b[A-Z]{5}[0-9]{4}[A-Z]\\b");
    private static final Pattern ACCOUNT_PATTERN = Pattern.compile("\\b\\d{10,16}\\b");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b");

	@Override
	public int getOrder() {
		// TODO Auto-generated method stub
		return 1;// run immediate after safeguardAdvisor
	}
	

	@Override
	public ChatClientRequest before(ChatClientRequest chatClientRequest, AdvisorChain advisorChain) {
		
		if(chatClientRequest.prompt().getUserMessage()==null  )
		{
			return chatClientRequest;
		}
		
		String originalText= chatClientRequest.prompt().getUserMessage().getText();
		if(originalText==null || originalText.isBlank())
		{
			return chatClientRequest;
		}
		
		Map<String, String> tokenMap = new HashMap<>();
		
		String maskedText = originalText;
		maskedText = maskPattern(maskedText, PAN_PATTERN, "PAN", tokenMap);
		maskedText = maskPattern(maskedText, ACCOUNT_PATTERN, "ACC", tokenMap);
		maskedText = maskPattern(maskedText, EMAIL_PATTERN, "EMAIL", tokenMap);
		 System.out.println("====================================================");
	        System.out.println("🔒 ORIGINAL PROMPT      : " + originalText);
	        System.out.println("🛡️ MASKED SENT TO GEMINI: " + maskedText);
	        System.out.println("🗝️ VAULT TOKEN MAP      : " + tokenMap);
	        System.out.println("====================================================");
	        
	        Prompt updatedPrompt=chatClientRequest.prompt().augmentUserMessage(maskedText);
		
		return chatClientRequest.mutate().prompt(updatedPrompt).context(PII_CONTEXT_KEY,tokenMap).build();
		// TODO Auto-generated method stub
	} 

	


	@Override
	public ChatClientResponse after(ChatClientResponse chatClientResponse, AdvisorChain advisorChain) {
		// TODO Auto-generated method stub
		
		ChatResponse chatResponse = chatClientResponse.chatResponse();
        if (chatResponse == null || chatResponse.getResults().isEmpty()||chatResponse.hasToolCalls()) {
            return chatClientResponse;
        }

        String rawAiText = chatResponse.getResult().getOutput().getText();
        if (rawAiText == null) {
            return chatClientResponse;
        }

        // Output Guardrail: Financial promises check
        String rawAiTextLower = rawAiText.toLowerCase();
        if (rawAiTextLower.contains("guaranteed return") || rawAiTextLower.contains("100% risk-free")) {
            throw new IllegalStateException("Compliance Guardrail: AI cannot promise guaranteed financial returns.");
        }

        System.out.println("🤖 RAW FROM GEMINI      : " + rawAiText);

        Map<String, String> tokenMap = (Map<String, String>) chatClientResponse.context().get(PII_CONTEXT_KEY);
        String unmaskedText = rawAiText;
        if (tokenMap != null && !tokenMap.isEmpty()) {
            for (Map.Entry<String, String> entry : tokenMap.entrySet()) {
                unmaskedText = unmaskedText.replace(entry.getKey(), entry.getValue());
            }
        }

        System.out.println("✅ UNMASKED FOR USER    : " + unmaskedText);

        Generation updatedGen = new Generation(
                new AssistantMessage(unmaskedText),
                chatResponse.getResult().getMetadata()
        );
        ChatResponse updatedResponse = new ChatResponse(List.of(updatedGen), chatResponse.getMetadata());

        return chatClientResponse.mutate()
                .chatResponse(updatedResponse)
                .build();
		
	}
	
	private String maskPattern(String input, Pattern pattern, String prefix, Map<String, String> tokenMap) {
		// TODO Auto-generated method stub
		
		 Matcher matcher = pattern.matcher(input);
		StringBuilder sb = new StringBuilder();
		int count = 1;
		while (matcher.find()) {
            String realValue = matcher.group();
            String token = "[" + prefix + "_" + count++ + "]";
            tokenMap.put(token, realValue);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(token));
        }
        matcher.appendTail(sb);
        return sb.toString();
    
	}

}
