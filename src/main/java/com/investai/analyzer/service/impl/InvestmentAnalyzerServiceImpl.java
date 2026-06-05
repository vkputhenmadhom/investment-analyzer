package com.investai.analyzer.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.investai.analyzer.model.dto.ChatResponse;
import com.investai.analyzer.model.dto.FinancialSummary;
import com.investai.analyzer.model.dto.PortfolioAllocationDto;
import com.investai.analyzer.model.dto.PortfolioRecommendationResponse;
import com.investai.analyzer.model.entity.PortfolioAllocation;
import com.investai.analyzer.model.entity.PortfolioRecommendation;
import com.investai.analyzer.model.entity.UserProfile;
import com.investai.analyzer.model.enums.InvestmentType;
import com.investai.analyzer.rag.InvestmentAdvisorAiService;
import com.investai.analyzer.repository.PortfolioRecommendationRepository;
import com.investai.analyzer.repository.UserProfileRepository;
import com.investai.analyzer.service.CsvIngestionService;
import com.investai.analyzer.service.InvestmentAnalyzerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class InvestmentAnalyzerServiceImpl implements InvestmentAnalyzerService {

    private final UserProfileRepository userProfileRepository;
    private final PortfolioRecommendationRepository recommendationRepository;
    private final CsvIngestionService csvIngestionService;
    private final InvestmentAdvisorAiService aiService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public PortfolioRecommendationResponse analyzeAndRecommend(String userEmail) {
        UserProfile user = userProfileRepository.findByEmail(userEmail)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + userEmail));

        FinancialSummary summary = csvIngestionService.getFinancialSummary(userEmail);

        // Build expense breakdown string for the prompt
        String expenseBreakdown = summary.getExpensesByCategory().entrySet().stream()
            .map(e -> e.getKey() + ": $" + e.getValue())
            .collect(Collectors.joining(", "));

        String riskProfile = user.getRiskProfile() != null
            ? user.getRiskProfile().name()
            : "MODERATE";
        int horizonYears = user.getInvestmentHorizonYears() != null
            ? user.getInvestmentHorizonYears()
            : 5;

        log.info("Invoking LLM portfolio analysis for user: {}", userEmail);

        String aiJson = aiService.generatePortfolioRecommendation(
            user.getName(),
            user.getAge() != null ? user.getAge() : 30,
            riskProfile,
            horizonYears,
            fmt(summary.getTotalBalance()),
            fmt(summary.getAverageMonthlyIncome()),
            fmt(summary.getAverageMonthlyExpenses()),
            fmt(summary.getInvestableSurplus()),
            expenseBreakdown
        );

        return parseAndPersist(aiJson, user, summary);
    }

    @Override
    @Transactional(readOnly = true)
    public PortfolioRecommendationResponse getLatestRecommendation(String userEmail) {
        UserProfile user = userProfileRepository.findByEmail(userEmail)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + userEmail));

        PortfolioRecommendation rec = recommendationRepository
            .findTopByUserProfileIdOrderByCreatedAtDesc(user.getId())
            .orElseThrow(() -> new IllegalStateException("No recommendations found for: " + userEmail));

        return toResponse(rec, user.getName());
    }

    @Override
    public ChatResponse chat(String userEmail, String message, String conversationId) {
        // Enrich the question with user context if available
        String enrichedQuestion = userProfileRepository.findByEmail(userEmail)
            .map(u -> "[User context: " + u.getName() + ", Risk: " + u.getRiskProfile() +
                      ", Horizon: " + u.getInvestmentHorizonYears() + " yrs] " + message)
            .orElse(message);

        String aiAnswer = aiService.chat(enrichedQuestion);
        String convId   = conversationId != null ? conversationId : UUID.randomUUID().toString();

        return ChatResponse.builder()
            .conversationId(convId)
            .userMessage(message)
            .aiResponse(aiAnswer)
            .timestamp(LocalDateTime.now())
            .build();
    }

    // -------------------------------------------------------------------------
    // Parse AI JSON → persist → build response DTO
    // -------------------------------------------------------------------------

    private PortfolioRecommendationResponse parseAndPersist(String aiJson,
                                                              UserProfile user,
                                                              FinancialSummary summary) {
        try {
            // Strip markdown code fences if present
            String cleaned = aiJson.trim()
                .replaceAll("(?s)^```json\\s*", "")
                .replaceAll("(?s)\\s*```$", "");

            JsonNode root = objectMapper.readTree(cleaned);

            String executiveSummary = root.path("executiveSummary").asText("");
            JsonNode growth         = root.path("projectedGrowth");
            JsonNode allocationsArr = root.path("allocations");

            BigDecimal totalInvestable = summary.getTotalBalance();

            PortfolioRecommendation rec = PortfolioRecommendation.builder()
                .userProfile(user)
                .totalInvestableAmount(totalInvestable)
                .riskProfile(user.getRiskProfile())
                .investmentHorizonYears(user.getInvestmentHorizonYears())
                .aiSummary(executiveSummary)
                .projectedValue1yr(bd(growth.path("oneYear")))
                .projectedValue3yr(bd(growth.path("threeYears")))
                .projectedValue5yr(bd(growth.path("fiveYears")))
                .projectedValue10yr(bd(growth.path("tenYears")))
                .build();

            List<PortfolioAllocation> allocations = new ArrayList<>();
            for (JsonNode node : allocationsArr) {
                InvestmentType type = parseInvestmentType(node.path("investmentType").asText());
                BigDecimal pct      = bd(node.path("allocationPercentage"));
                BigDecimal amount   = totalInvestable.multiply(pct)
                                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

                List<String> instruments = new ArrayList<>();
                node.path("suggestedInstruments").forEach(n -> instruments.add(n.asText()));

                PortfolioAllocation alloc = PortfolioAllocation.builder()
                    .recommendation(rec)
                    .investmentType(type)
                    .allocationPercentage(pct)
                    .allocatedAmount(amount)
                    .suggestedInstruments(objectMapper.writeValueAsString(instruments))
                    .expectedAnnualReturnPct(bd(node.path("expectedAnnualReturnPct")))
                    .rationale(node.path("rationale").asText(""))
                    .build();
                allocations.add(alloc);
            }
            rec.setAllocations(allocations);
            PortfolioRecommendation saved = recommendationRepository.save(rec);
            return toResponse(saved, user.getName());

        } catch (Exception e) {
            log.error("Failed to parse AI JSON response: {}", e.getMessage());
            throw new RuntimeException("Failed to parse AI portfolio recommendation", e);
        }
    }

    private PortfolioRecommendationResponse toResponse(PortfolioRecommendation rec, String userName) {
        List<PortfolioAllocationDto> allocs = rec.getAllocations().stream()
            .map(a -> {
                List<String> instruments = new ArrayList<>();
                try {
                    JsonNode arr = objectMapper.readTree(
                        a.getSuggestedInstruments() != null ? a.getSuggestedInstruments() : "[]");
                    arr.forEach(n -> instruments.add(n.asText()));
                } catch (Exception ignored) {}

                return PortfolioAllocationDto.builder()
                    .investmentType(a.getInvestmentType())
                    .allocationPercentage(a.getAllocationPercentage())
                    .allocatedAmount(a.getAllocatedAmount())
                    .suggestedInstruments(instruments)
                    .expectedAnnualReturnPct(a.getExpectedAnnualReturnPct())
                    .rationale(a.getRationale())
                    .build();
            })
            .collect(Collectors.toList());

        // Compute total return % if projections available
        BigDecimal totalReturnPct = BigDecimal.ZERO;
        if (rec.getTotalInvestableAmount() != null
                && rec.getTotalInvestableAmount().compareTo(BigDecimal.ZERO) > 0
                && rec.getProjectedValue5yr() != null) {
            totalReturnPct = rec.getProjectedValue5yr()
                .subtract(rec.getTotalInvestableAmount())
                .divide(rec.getTotalInvestableAmount(), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
        }

        return PortfolioRecommendationResponse.builder()
            .id(rec.getId())
            .userName(userName)
            .totalInvestableAmount(rec.getTotalInvestableAmount())
            .riskProfile(rec.getRiskProfile())
            .investmentHorizonYears(rec.getInvestmentHorizonYears())
            .aiSummary(rec.getAiSummary())
            .projectedGrowth(PortfolioRecommendationResponse.ProjectedGrowth.builder()
                .oneYear(rec.getProjectedValue1yr())
                .threeYears(rec.getProjectedValue3yr())
                .fiveYears(rec.getProjectedValue5yr())
                .tenYears(rec.getProjectedValue10yr())
                .totalReturnPct(totalReturnPct)
                .build())
            .allocations(allocs)
            .generatedAt(rec.getCreatedAt())
            .build();
    }

    // -------------------------------------------------------------------------
    // Utility helpers
    // -------------------------------------------------------------------------

    private BigDecimal bd(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) return BigDecimal.ZERO;
        try { return new BigDecimal(node.asText()).setScale(2, RoundingMode.HALF_UP); }
        catch (NumberFormatException e) { return BigDecimal.ZERO; }
    }

    private String fmt(BigDecimal v) {
        return v != null ? "$" + v.toPlainString() : "$0.00";
    }

    private InvestmentType parseInvestmentType(String raw) {
        try { return InvestmentType.valueOf(raw.trim().toUpperCase()); }
        catch (Exception e) { return InvestmentType.ETF; }
    }

    // ObjectMapper is auto-configured by Spring Boot; inject via constructor
    // (declared in @RequiredArgsConstructor above)
}
