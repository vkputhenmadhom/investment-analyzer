package com.investai.analyzer.model.entity;

import com.investai.analyzer.model.enums.InvestmentType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "portfolio_allocations")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PortfolioAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recommendation_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private PortfolioRecommendation recommendation;

    @Enumerated(EnumType.STRING)
    @Column(name = "investment_type", nullable = false)
    private InvestmentType investmentType;

    @Column(name = "allocation_percentage", precision = 5, scale = 2)
    private BigDecimal allocationPercentage;

    @Column(name = "allocated_amount", precision = 15, scale = 2)
    private BigDecimal allocatedAmount;

    @Column(name = "suggested_instruments", columnDefinition = "TEXT")
    private String suggestedInstruments; // JSON list of specific tickers/fund names

    @Column(name = "expected_annual_return_pct", precision = 5, scale = 2)
    private BigDecimal expectedAnnualReturnPct;

    @Column(length = 1000)
    private String rationale;
}
