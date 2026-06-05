package com.investai.analyzer.model.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
public class FinancialSummary {
    private String userEmail;
    private BigDecimal totalBalance;          // sum across all accounts
    private BigDecimal averageMonthlyIncome;
    private BigDecimal averageMonthlyExpenses;
    private BigDecimal averageMonthlySavings;
    private BigDecimal investableSurplus;     // conservative investable amount
    private Map<String, BigDecimal> expensesByCategory;
    private Map<String, BigDecimal> balanceByAccount;
    private int transactionCount;
    private String analysisPeriod;           // e.g. "Jan 2024 - Dec 2024"
}
