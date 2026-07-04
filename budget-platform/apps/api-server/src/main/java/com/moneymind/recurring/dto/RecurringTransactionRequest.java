package com.moneymind.recurring.dto;

import com.moneymind.recurring.entity.RecurrenceFrequency;
import com.moneymind.transaction.entity.TransactionType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RecurringTransactionRequest(
        @NotNull TransactionType type,
        @NotNull Long walletId,
        Long toWalletId,
        Long categoryId,
        @NotNull @Positive BigDecimal amount,
        @Size(max = 255) String description,
        @NotNull RecurrenceFrequency frequency,
        // "every N units"; null defaults to 1.
        @Positive Integer intervalCount,
        @NotNull LocalDate startDate,
        LocalDate endDate
) {}
