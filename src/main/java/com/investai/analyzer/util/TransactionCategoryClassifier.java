package com.investai.analyzer.util;

import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Heuristic classifier for transaction descriptions.
 * In production, this could be replaced with an AI-based classifier.
 */
@Component
public class TransactionCategoryClassifier {

    private static final Map<String, String[]> CATEGORY_KEYWORDS = Map.of(
        "SALARY",        new String[]{"salary", "payroll", "paycheck", "wages", "employer"},
        "RENT",          new String[]{"rent", "lease", "landlord", "housing"},
        "FOOD",          new String[]{"grocery", "supermarket", "restaurant", "uber eats", "doordash", "food"},
        "UTILITIES",     new String[]{"electric", "gas", "water", "internet", "phone", "utility"},
        "TRANSPORT",     new String[]{"uber", "lyft", "taxi", "fuel", "parking", "transit", "metro"},
        "ENTERTAINMENT", new String[]{"netflix", "spotify", "cinema", "movie", "gaming", "amazon prime"},
        "HEALTHCARE",    new String[]{"pharmacy", "hospital", "clinic", "doctor", "medical", "dental"},
        "INVESTMENT",    new String[]{"brokerage", "vanguard", "fidelity", "schwab", "robinhood", "etf", "stock"},
        "INSURANCE",     new String[]{"insurance", "premium", "coverage"},
        "SHOPPING",      new String[]{"amazon", "walmart", "target", "mall", "clothing", "apparel"}
    );

    public String classify(String description) {
        if (description == null) return "OTHER";
        String lower = description.toLowerCase();
        for (Map.Entry<String, String[]> entry : CATEGORY_KEYWORDS.entrySet()) {
            for (String keyword : entry.getValue()) {
                if (lower.contains(keyword)) {
                    return entry.getKey();
                }
            }
        }
        return "OTHER";
    }
}
