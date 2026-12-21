package com.fprc.agent.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;

@Service
public class ComplianceRagService {
	
	private final VectorStore vectorstore;

	public ComplianceRagService(VectorStore vectorstore) {
		
		this.vectorstore = vectorstore;
	}
	
	@Value("classpath:regulatory-policies.txt")
	private Resource policyResource;
	
	@PostConstruct
	public void loadPolicyOnStartup() throws IOException
	{
		String content = policyResource.getContentAsString(StandardCharsets.UTF_8);
		
		List<Document> chunks= Arrays.stream(content.split("\\R\\R+")).map(String::trim).
				filter(c->!c.isBlank()).map(c->new Document(c, Map.of("department","COMPLIANCE", "classification", "INTERNAL"))).toList();
	
		vectorstore.add(chunks);
		System.out.println(">> [RAG INIT] Indexed " + chunks.size() + " regulatory policy chunks into VectorStore.");
		
	}
	
	public String searchComplianceRules(String query)
	{
		SearchRequest request = SearchRequest.builder()
				.query(query).topK(3).similarityThreshold(0.1)
				.filterExpression("department == 'COMPLIANCE' && classification == 'INTERNAL'").build();
		List<Document> matches= vectorstore.similaritySearch(request);
		if (matches == null || matches.isEmpty()) {
            return "No matching regulatory policy found.";
        }
		return matches.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n---\n"));
	}
	

}
