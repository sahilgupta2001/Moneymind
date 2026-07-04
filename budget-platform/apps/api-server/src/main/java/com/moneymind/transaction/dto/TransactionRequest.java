package com.moneymind.transaction.dto;

import com.moneymind.transaction.entity.TransactionType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TransactionRequest(
        @NotNull TransactionType type,
        @NotNull Long walletId,
        Long toWalletId,
        Long categoryId,
        @NotNull @Positive BigDecimal amount,
        @Size(max = 255) String description,
        LocalDate occurredOn,
        // Tax / GST tagging (all optional).
        @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal gstRate,
        @Size(max = 20) String hsnSac,
        @Size(max = 20) String deductionSection,
        Boolean businessExpense,
        @PositiveOrZero BigDecimal tdsAmount
) {}
