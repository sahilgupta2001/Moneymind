package com.moneymind.reconciliation.dto;

import com.moneymind.transaction.entity.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Bank-reconciliation view for one wallet. clearedBalance = book balance minus the net effect of
 * un-reconciled lines; it should match the bank statement's closing balance when fully reconciled.
 */
public record ReconciliationResponse(
        Long walletId,
        String walletName,
        String currency,
        BigDecimal bookBalance,
        BigDecimal clearedBalance,
        int unreconciledCount,
        List<ReconLine> lines
) {
    public record ReconLine(
            Long transactionId,
            LocalDate occurredOn,
            String description,
            TransactionType type,
            BigDecimal effect,   // signed effect on this wallet
            boolean reconciled
    ) {}
}
