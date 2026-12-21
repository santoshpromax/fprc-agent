package com.fprc.agent.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.AbstractEmbeddingModel;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class VectorStoreConfig {
	
	
	 @Bean
	    public EmbeddingModel embeddingModel() {
	        return new AbstractEmbeddingModel() {
	            @Override
	            public EmbeddingResponse call(EmbeddingRequest request) {
	                List<Embedding> embeddings = new ArrayList<>();
	                List<String> instructions = request.getInstructions();
	                for (int i = 0; i < instructions.size(); i++) {
	                    embeddings.add(new Embedding(createVector(instructions.get(i)), i));
	                }
	                return new EmbeddingResponse(embeddings);
	            }

	            @Override
	            public float[] embed(Document document) {
	                return createVector(document.getText());
	            }

	            private float[] createVector(String text) {
	                float[] vector = new float[64];
	                if (text == null || text.isBlank()) return vector;
	                for (String word : text.toLowerCase().split("\\W+")) {
	                    if (!word.isBlank()) {
	                        int index = Math.abs(word.hashCode()) % 64;
	                        vector[index] += 1.0f;
	                    }
	                }
	                float norm = 0.0f;
	                for (float v : vector) norm += v * v;
	                norm = (float) Math.sqrt(norm);
	                if (norm > 0) {
	                    for (int i = 0; i < vector.length; i++) vector[i] /= norm;
	                }
	                return vector;
	            }
	        };
	    }
	 
	 @Bean
	    public VectorStore vectorStore(EmbeddingModel embeddingModel) {
	        return SimpleVectorStore.builder(embeddingModel).build();
	    }

}
