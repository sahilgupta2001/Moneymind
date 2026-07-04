package com.moneymind.ledger.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Balance Sheet as of a date, from the ledger. Assets = Liabilities + Equity + Retained earnings. */
public record BalanceSheetResponse(
        LocalDate asOf,
        String baseCurrency,
        List<LineItem> assets,
        BigDecimal totalAssets,
        List<LineItem> liabilities,
        BigDecimal totalLiabilities,
        List<LineItem> equity,
        BigDecimal totalEquity,
        BigDecimal retainedEarnings,
        BigDecimal totalLiabilitiesAndEquity,
        boolean balanced
) {
    public record LineItem(String name, BigDecimal amount) {}
}
