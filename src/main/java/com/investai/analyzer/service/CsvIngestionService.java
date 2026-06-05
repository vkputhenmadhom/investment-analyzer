package com.investai.analyzer.service;

import com.investai.analyzer.model.dto.FinancialSummary;
import org.springframework.web.multipart.MultipartFile;

public interface CsvIngestionService {
    /**
     * Parse a bank statement CSV and persist transactions for the given user.
     * Returns a summary of the analysed financial data.
     *
     * Expected CSV columns (flexible, auto-detected):
     *   Date, Description, Amount, Type (CREDIT/DEBIT), Balance
     */
    FinancialSummary ingestBankStatement(String userEmail, String accountName, String bankName, MultipartFile file);

    /**
     * Recompute and return financial summary for a user from stored transactions.
     */
    FinancialSummary getFinancialSummary(String userEmail);
}
