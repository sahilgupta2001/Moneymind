package com.moneymind.budget.dto;

import com.moneymind.budget.entity.BudgetPeriod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record BudgetRequest(
        @NotNull Long categoryId,
        @NotNull @Positive BigDecimal amount,
        @NotNull BudgetPeriod period
) {}
