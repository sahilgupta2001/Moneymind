package com.moneymind.currency.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Aggregated net worth across all wallets, expressed in the user's base currency.
 *
 * @param baseCurrency      the currency every total is converted into
 * @param totalInBase       sum of all convertible wallet balances in base currency
 * @param byCurrency        per-currency breakdown (original balance + converted figure)
 * @param missingRates      currencies held in wallets that have no path to the base currency
 *                          (excluded from {@code totalInBase} — the UI should prompt to add a rate)
 */
public record NetWorthResponse(
        String baseCurrency,
        BigDecimal totalInBase,
        List<CurrencyBalance> byCurrency,
        List<String> missingRates
) {
    public record CurrencyBalance(
            String currency,
            BigDecimal balance,
            BigDecimal balanceInBase,
            boolean converted
    ) {}
}
