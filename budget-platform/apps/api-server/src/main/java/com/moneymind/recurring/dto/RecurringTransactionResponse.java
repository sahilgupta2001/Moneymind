package com.moneymind.recurring.dto;

import com.moneymind.recurring.entity.RecurrenceFrequency;
import com.moneymind.transaction.entity.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record RecurringTransactionResponse(
        Long id,
        TransactionType type,
        Long walletId,
        String walletName,
        Long toWalletId,
        String toWalletName,
        Long categoryId,
        String categoryName,
        BigDecimal amount,
        String description,
        RecurrenceFrequency frequency,
        int intervalCount,
        LocalDate startDate,
        LocalDate nextRunDate,
        LocalDate endDate,
        boolean active,
        LocalDateTime createdAt
) {}
