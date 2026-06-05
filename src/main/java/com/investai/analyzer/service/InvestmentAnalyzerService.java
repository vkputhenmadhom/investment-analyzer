package com.investai.analyzer.service;

import com.investai.analyzer.model.dto.ChatResponse;
import com.investai.analyzer.model.dto.PortfolioRecommendationResponse;

public interface InvestmentAnalyzerService {
    /**
     * Run full AI-powered portfolio analysis for the given user.
     * Fetches financial data, invokes LLM+RAG pipeline, persists and returns recommendation.
     */
    PortfolioRecommendationResponse analyzeAndRecommend(String userEmail);

    /**
     * Retrieve the most recent recommendation for a user.
     */
    PortfolioRecommendationResponse getLatestRecommendation(String userEmail);

    /**
     * Open-ended investment Q&A via RAG chat.
     */
    ChatResponse chat(String userEmail, String message, String conversationId);
}
