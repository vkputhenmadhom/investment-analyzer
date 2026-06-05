package com.investai.analyzer.config;

import com.investai.analyzer.rag.InvestmentAdvisorAiService;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.service.AiServices;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiServiceConfig {

    /**
     * Wires the LangChain4j AiService with:
     *  - OpenAI chat model
     *  - pgvector RAG content retriever
     */
    @Bean
    public InvestmentAdvisorAiService investmentAdvisorAiService(
            ChatModel chatModel,
            ContentRetriever contentRetriever) {

        return AiServices.builder(InvestmentAdvisorAiService.class)
            .chatModel(chatModel)
            .contentRetriever(contentRetriever)
            .build();
    }
}
