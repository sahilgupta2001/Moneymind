package com.moneymind.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Estimated Indian income tax on the period's income, under both the old and new regimes
 * (FY 2024-25 / AY 2025-26 slabs, incl. 87A rebate and 4% cess). For estimation only — not advice.
 */
public record TaxEstimateResponse(
        LocalDate from,
        LocalDate to,
        String baseCurrency,
        BigDecimal grossIncome,
        // Old regime (deductions allowed, capped per section)
        List<DeductionApplied> deductionsApplied,
        BigDecimal totalDeductions,
        BigDecimal taxableOldRegime,
        BigDecimal taxOldRegime,
        // New regime (deductions not allowed)
        BigDecimal taxableNewRegime,
        BigDecimal taxNewRegime,
        // Recommendation
        String recommendedRegime,   // "OLD" | "NEW"
        BigDecimal recommendedTax,
        BigDecimal estimatedSaving   // |old - new|
) {
    /** A deduction section after applying its statutory cap. */
    public record DeductionApplied(String section, BigDecimal claimed, BigDecimal allowed) {}
}
