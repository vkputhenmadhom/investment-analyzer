package com.investai.analyzer.model.dto;

import com.investai.analyzer.model.enums.RiskProfile;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class PortfolioRecommendationResponse {
    private Long id;
    private String userName;
    private BigDecimal totalInvestableAmount;
    private RiskProfile riskProfile;
    private Integer investmentHorizonYears;
    private String aiSummary;
    private ProjectedGrowth projectedGrowth;
    private List<PortfolioAllocationDto> allocations;
    private LocalDateTime generatedAt;

    @Data
    @Builder
    public static class ProjectedGrowth {
        private BigDecimal oneYear;
        private BigDecimal threeYears;
        private BigDecimal fiveYears;
        private BigDecimal tenYears;
        private BigDecimal totalReturnPct;
    }
}
