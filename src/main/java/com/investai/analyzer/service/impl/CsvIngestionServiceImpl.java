package com.investai.analyzer.service.impl;

import com.investai.analyzer.model.dto.FinancialSummary;
import com.investai.analyzer.model.entity.BankAccount;
import com.investai.analyzer.model.entity.Transaction;
import com.investai.analyzer.model.entity.UserProfile;
import com.investai.analyzer.model.enums.TransactionType;
import com.investai.analyzer.repository.BankAccountRepository;
import com.investai.analyzer.repository.TransactionRepository;
import com.investai.analyzer.repository.UserProfileRepository;
import com.investai.analyzer.service.CsvIngestionService;
import com.investai.analyzer.util.TransactionCategoryClassifier;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class CsvIngestionServiceImpl implements CsvIngestionService {

    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
        DateTimeFormatter.ofPattern("MM/dd/yyyy"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd"),
        DateTimeFormatter.ofPattern("dd-MM-yyyy"),
        DateTimeFormatter.ofPattern("MM-dd-yyyy")
    );

    private final UserProfileRepository userProfileRepository;
    private final BankAccountRepository bankAccountRepository;
    private final TransactionRepository transactionRepository;
    private final TransactionCategoryClassifier classifier;

    @Override
    @Transactional
    public FinancialSummary ingestBankStatement(String userEmail, String accountName,
                                                 String bankName, MultipartFile file) {
        UserProfile user = userProfileRepository.findByEmail(userEmail)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + userEmail));

        BankAccount account = BankAccount.builder()
            .userProfile(user)
            .accountName(accountName)
            .bankName(bankName)
            .accountType("SAVINGS")
            .currentBalance(BigDecimal.ZERO)
            .build();
        account = bankAccountRepository.save(account);

        List<Transaction> transactions = parseCsv(file, account);
        transactionRepository.saveAll(transactions);

        // Update balance from last transaction
        if (!transactions.isEmpty()) {
            Transaction last = transactions.get(transactions.size() - 1);
            if (last.getBalanceAfter() != null) {
                account.setCurrentBalance(last.getBalanceAfter());
                bankAccountRepository.save(account);
            }
        }

        updateUserFinancialProfile(user);
        return buildFinancialSummary(user);
    }

    @Override
    @Transactional(readOnly = true)
    public FinancialSummary getFinancialSummary(String userEmail) {
        UserProfile user = userProfileRepository.findByEmail(userEmail)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + userEmail));
        return buildFinancialSummary(user);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private List<Transaction> parseCsv(MultipartFile file, BankAccount account) {
        List<Transaction> result = new ArrayList<>();
        try (CSVReader reader = new CSVReader(new InputStreamReader(file.getInputStream()))) {
            String[] header = reader.readNext(); // skip header
            if (header == null) return result;

            // Detect column indices
            Map<String, Integer> colIndex = detectColumns(header);

            String[] row;
            while ((row = reader.readNext()) != null) {
                if (row.length == 0 || isBlankRow(row)) continue;
                try {
                    Transaction tx = parseRow(row, colIndex, account);
                    if (tx != null) result.add(tx);
                } catch (Exception e) {
                    log.warn("Skipping unparseable row: {} — {}", Arrays.toString(row), e.getMessage());
                }
            }
        } catch (IOException | CsvValidationException e) {
            throw new RuntimeException("Failed to parse CSV file: " + e.getMessage(), e);
        }
        return result;
    }

    private Map<String, Integer> detectColumns(String[] header) {
        Map<String, Integer> idx = new HashMap<>();
        for (int i = 0; i < header.length; i++) {
            String h = header[i].trim().toLowerCase();
            if (h.contains("date"))        idx.put("date", i);
            else if (h.contains("desc") || h.contains("narration") || h.contains("particulars")) idx.put("desc", i);
            else if (h.contains("debit") || h.contains("withdrawal")) idx.put("debit", i);
            else if (h.contains("credit") || h.contains("deposit"))  idx.put("credit", i);
            else if (h.contains("amount"))  idx.put("amount", i);
            else if (h.contains("type"))    idx.put("type", i);
            else if (h.contains("balance")) idx.put("balance", i);
        }
        return idx;
    }

    private Transaction parseRow(String[] row, Map<String, Integer> col, BankAccount account) {
        String dateStr    = safeGet(row, col.get("date"));
        String desc       = safeGet(row, col.get("desc"));
        String amountStr  = safeGet(row, col.get("amount"));
        String debitStr   = safeGet(row, col.get("debit"));
        String creditStr  = safeGet(row, col.get("credit"));
        String typeStr    = safeGet(row, col.get("type"));
        String balanceStr = safeGet(row, col.get("balance"));

        LocalDate date = parseDate(dateStr);
        if (date == null) return null;

        BigDecimal amount;
        TransactionType type;

        if (!debitStr.isEmpty() && !debitStr.equals("0") && !debitStr.equals("0.00")) {
            amount = parseMoney(debitStr);
            type   = TransactionType.DEBIT;
        } else if (!creditStr.isEmpty() && !creditStr.equals("0") && !creditStr.equals("0.00")) {
            amount = parseMoney(creditStr);
            type   = TransactionType.CREDIT;
        } else if (!amountStr.isEmpty()) {
            amount = parseMoney(amountStr).abs();
            type   = typeStr.equalsIgnoreCase("CREDIT") ? TransactionType.CREDIT : TransactionType.DEBIT;
        } else {
            return null;
        }

        return Transaction.builder()
            .bankAccount(account)
            .transactionDate(date)
            .description(desc.isBlank() ? "N/A" : desc)
            .amount(amount)
            .transactionType(type)
            .category(classifier.classify(desc))
            .balanceAfter(balanceStr.isEmpty() ? null : parseMoney(balanceStr))
            .build();
    }

    private void updateUserFinancialProfile(UserProfile user) {
        List<BankAccount> accounts = bankAccountRepository.findByUserProfileId(user.getId());
        BigDecimal totalBalance = accounts.stream()
            .map(a -> a.getCurrentBalance() != null ? a.getCurrentBalance() : BigDecimal.ZERO)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Aggregate monthly income and expenses across accounts
        BigDecimal totalIncome = BigDecimal.ZERO;
        BigDecimal totalExpenses = BigDecimal.ZERO;
        for (BankAccount acc : accounts) {
            BigDecimal income = transactionRepository.sumAmountByAccountIdAndType(acc.getId(), TransactionType.CREDIT);
            BigDecimal expense = transactionRepository.sumAmountByAccountIdAndType(acc.getId(), TransactionType.DEBIT);
            totalIncome   = totalIncome.add(income   != null ? income   : BigDecimal.ZERO);
            totalExpenses = totalExpenses.add(expense != null ? expense : BigDecimal.ZERO);
        }

        // Assume data covers ~12 months; divide by 12 for monthly averages
        BigDecimal monthlyIncome   = totalIncome.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
        BigDecimal monthlyExpenses = totalExpenses.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
        BigDecimal surplus         = monthlyIncome.subtract(monthlyExpenses);

        user.setTotalSavings(totalBalance);
        user.setMonthlyIncome(monthlyIncome);
        user.setMonthlyExpenses(monthlyExpenses);
        // Investable surplus = 70% of monthly savings (keep 30% as emergency fund buffer)
        user.setInvestableSurplus(surplus.compareTo(BigDecimal.ZERO) > 0
            ? surplus.multiply(BigDecimal.valueOf(0.70)).setScale(2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO);
        userProfileRepository.save(user);
    }

    private FinancialSummary buildFinancialSummary(UserProfile user) {
        List<BankAccount> accounts = bankAccountRepository.findByUserProfileId(user.getId());
        Map<String, BigDecimal> balanceByAccount = new LinkedHashMap<>();
        accounts.forEach(a -> balanceByAccount.put(a.getAccountName(),
            a.getCurrentBalance() != null ? a.getCurrentBalance() : BigDecimal.ZERO));

        BigDecimal totalBalance = balanceByAccount.values().stream()
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Expense breakdown
        Map<String, BigDecimal> expensesByCategory = new LinkedHashMap<>();
        List<Object[]> rows = transactionRepository.sumExpensesByCategoryForUser(user.getId());
        rows.forEach(r -> expensesByCategory.put((String) r[0], (BigDecimal) r[1]));

        BigDecimal monthlyIncome   = user.getMonthlyIncome()   != null ? user.getMonthlyIncome()   : BigDecimal.ZERO;
        BigDecimal monthlyExpenses = user.getMonthlyExpenses() != null ? user.getMonthlyExpenses() : BigDecimal.ZERO;

        return FinancialSummary.builder()
            .userEmail(user.getEmail())
            .totalBalance(totalBalance)
            .averageMonthlyIncome(monthlyIncome)
            .averageMonthlyExpenses(monthlyExpenses)
            .averageMonthlySavings(monthlyIncome.subtract(monthlyExpenses))
            .investableSurplus(user.getInvestableSurplus() != null ? user.getInvestableSurplus() : BigDecimal.ZERO)
            .expensesByCategory(expensesByCategory)
            .balanceByAccount(balanceByAccount)
            .analysisPeriod("Last 12 months")
            .build();
    }

    // -------------------------------------------------------------------------
    // Utility parsers
    // -------------------------------------------------------------------------

    private LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String cleaned = raw.trim().replaceAll("[\"']", "");
        for (DateTimeFormatter fmt : DATE_FORMATS) {
            try { return LocalDate.parse(cleaned, fmt); } catch (DateTimeParseException ignored) {}
        }
        log.warn("Could not parse date: {}", raw);
        return null;
    }

    private BigDecimal parseMoney(String raw) {
        if (raw == null || raw.isBlank()) return BigDecimal.ZERO;
        String cleaned = raw.trim().replaceAll("[\"',$£€₹]", "").replace(",", "");
        if (cleaned.isBlank()) return BigDecimal.ZERO;
        return new BigDecimal(cleaned).setScale(2, RoundingMode.HALF_UP);
    }

    private String safeGet(String[] row, Integer idx) {
        if (idx == null || idx >= row.length) return "";
        return row[idx] == null ? "" : row[idx].trim();
    }

    private boolean isBlankRow(String[] row) {
        return Arrays.stream(row).allMatch(c -> c == null || c.isBlank());
    }
}
