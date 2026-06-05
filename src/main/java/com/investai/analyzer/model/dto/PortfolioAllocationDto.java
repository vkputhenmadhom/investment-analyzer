package com.investai.analyzer.model.dto;

import com.investai.analyzer.model.enums.InvestmentType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class PortfolioAllocationDto {
    private InvestmentType investmentType;
    private BigDecimal allocationPercentage;
    private BigDecimal allocatedAmount;
    private List<String> suggestedInstruments;
    private BigDecimal expectedAnnualReturnPct;
    private String rationale;
}
