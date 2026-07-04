package com.moneymind.budget.dto;

import com.moneymind.budget.entity.BudgetPeriod;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BudgetResponse(
        Long id,
        Long categoryId,
        String categoryName,
        BudgetPeriod period,
        BigDecimal amount,
        BigDecimal spent,
        BigDecimal remaining,
        LocalDate periodStart,
        LocalDate periodEnd
) {}
