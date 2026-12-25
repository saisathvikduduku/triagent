package com.triagent.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the ChatClient with RAG: every question first searches the runbook
 * vector store, and the top matches are injected into the prompt as context.
 */
@Configuration
public class AiConfig {

    private static final String SYSTEM_PROMPT = """
            Start directly with the steps. Never mention "context" or "runbook context" in your answer.
            You are Triagent, an on-call SRE assistant.
            Answer ONLY from the runbook context provided to you.
            - Give numbered, actionable steps an engineer can follow during an incident.
            - Include exact commands when the runbook has them.
            - Name the runbook you used at the end, e.g. "Source: payment-service-high-latency".
            - If the context does not cover the question, say:
              "I couldn't find this in the runbooks." and suggest who to escalate to.
            Never invent commands, hostnames, or thresholds.
            """;

    @Bean
    ChatClient chatClient(ChatClient.Builder builder, VectorStore vectorStore) {
        return builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(
                        QuestionAnswerAdvisor.builder(vectorStore)
                                .searchRequest(SearchRequest.builder()
                                        .topK(4)
                                        .similarityThreshold(0.6)
                                        .build())
                                .build(),
                        new SimpleLoggerAdvisor())
                .build();
    }
}
