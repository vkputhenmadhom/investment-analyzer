package com.investai.analyzer.model.entity;

import com.investai.analyzer.model.enums.RiskProfile;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "portfolio_recommendations")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PortfolioRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_profile_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private UserProfile userProfile;

    @Column(name = "total_investable_amount", precision = 15, scale = 2)
    private BigDecimal totalInvestableAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_profile")
    private RiskProfile riskProfile;

    @Column(name = "investment_horizon_years")
    private Integer investmentHorizonYears;

    @Column(name = "ai_summary", columnDefinition = "TEXT")
    private String aiSummary;

    @Column(name = "projected_value_1yr", precision = 15, scale = 2)
    private BigDecimal projectedValue1yr;

    @Column(name = "projected_value_3yr", precision = 15, scale = 2)
    private BigDecimal projectedValue3yr;

    @Column(name = "projected_value_5yr", precision = 15, scale = 2)
    private BigDecimal projectedValue5yr;

    @Column(name = "projected_value_10yr", precision = 15, scale = 2)
    private BigDecimal projectedValue10yr;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "recommendation", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @Builder.Default
    private List<PortfolioAllocation> allocations = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
