package com.investai.analyzer.controller;

import com.investai.analyzer.model.dto.FinancialSummary;
import com.investai.analyzer.service.CsvIngestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/bank-statements")
@RequiredArgsConstructor
@Tag(name = "Bank Statements", description = "Upload and analyse bank statement CSV files")
public class BankStatementController {

    private final CsvIngestionService csvIngestionService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a bank statement CSV",
               description = "Parses the CSV, categorises transactions, and updates the user's financial profile")
    public ResponseEntity<FinancialSummary> uploadStatement(
            @RequestParam String userEmail,
            @RequestParam String accountName,
            @RequestParam(defaultValue = "My Bank") String bankName,
            @RequestPart("file") MultipartFile file) {

        FinancialSummary summary = csvIngestionService.ingestBankStatement(
            userEmail, accountName, bankName, file);
        return ResponseEntity.ok(summary);
    }

    @GetMapping("/summary")
    @Operation(summary = "Get aggregated financial summary for a user")
    public ResponseEntity<FinancialSummary> getSummary(@RequestParam String userEmail) {
        return ResponseEntity.ok(csvIngestionService.getFinancialSummary(userEmail));
    }
}
