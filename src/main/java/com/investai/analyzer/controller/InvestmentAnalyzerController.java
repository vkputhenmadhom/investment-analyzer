package com.investai.analyzer.controller;

import com.investai.analyzer.model.dto.ChatRequest;
import com.investai.analyzer.model.dto.ChatResponse;
import com.investai.analyzer.model.dto.PortfolioRecommendationResponse;
import com.investai.analyzer.service.InvestmentAnalyzerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/analyze")
@RequiredArgsConstructor
@Tag(name = "Investment Analyzer", description = "AI-powered portfolio analysis and investment recommendations")
public class InvestmentAnalyzerController {

    private final InvestmentAnalyzerService investmentAnalyzerService;

    @PostMapping("/portfolio")
    @Operation(summary = "Generate AI portfolio recommendation",
               description = "Analyses the user's financial data and generates a diversified portfolio recommendation " +
                             "with projected growth across Stocks, ETFs, Mutual Funds, SIPs, and more.")
    public ResponseEntity<PortfolioRecommendationResponse> generateRecommendation(
            @RequestParam String userEmail) {
        return ResponseEntity.ok(investmentAnalyzerService.analyzeAndRecommend(userEmail));
    }

    @GetMapping("/portfolio/latest")
    @Operation(summary = "Get the most recent portfolio recommendation")
    public ResponseEntity<PortfolioRecommendationResponse> getLatest(
            @RequestParam String userEmail) {
        return ResponseEntity.ok(investmentAnalyzerService.getLatestRecommendation(userEmail));
    }

    @PostMapping("/chat")
    @Operation(summary = "Ask the AI investment advisor a question",
               description = "RAG-powered Q&A — answers are grounded in the financial knowledge base.")
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        ChatResponse response = investmentAnalyzerService.chat(
            request.getUserEmail(),
            request.getMessage(),
            request.getConversationId()
        );
        return ResponseEntity.ok(response);
    }
}
