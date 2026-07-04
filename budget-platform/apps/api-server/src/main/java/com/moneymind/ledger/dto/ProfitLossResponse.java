package com.moneymind.ledger.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Profit & Loss (income statement) for a period, from the ledger. */
public record ProfitLossResponse(
        LocalDate from,
        LocalDate to,
        String baseCurrency,
        List<LineItem> income,
        BigDecimal totalIncome,
        List<LineItem> expenses,
        BigDecimal totalExpense,
        BigDecimal netProfit
) {
    public record LineItem(String name, BigDecimal amount) {}
}
