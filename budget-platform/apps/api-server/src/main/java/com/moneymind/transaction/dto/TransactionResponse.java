package com.moneymind.transaction.dto;

import com.moneymind.transaction.entity.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record TransactionResponse(
        Long id,
        TransactionType type,
        Long walletId,
        String walletName,
        Long toWalletId,
        String toWalletName,
        Long categoryId,
        String categoryName,
        BigDecimal amount,
        BigDecimal toAmount,
        String description,
        LocalDate occurredOn,
        BigDecimal gstRate,
        String hsnSac,
        String deductionSection,
        boolean businessExpense,
        BigDecimal tdsAmount,
        boolean reconciled,
        LocalDateTime createdAt
) {}
