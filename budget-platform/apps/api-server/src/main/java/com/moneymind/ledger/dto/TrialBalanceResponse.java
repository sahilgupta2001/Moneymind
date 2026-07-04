package com.moneymind.ledger.dto;

import com.moneymind.ledger.entity.AccountType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** A trial balance as of a date: each account's net balance in a debit or credit column. */
public record TrialBalanceResponse(
        LocalDate asOf,
        String baseCurrency,
        List<Row> rows,
        BigDecimal totalDebit,
        BigDecimal totalCredit,
        boolean balanced
) {
    public record Row(Long accountId, String name, AccountType accountType, BigDecimal debit, BigDecimal credit) {}
}
