package com.moneymind.goal.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record GoalResponse(
        Long id,
        String name,
        BigDecimal targetAmount,
        BigDecimal currentAmount,
        BigDecimal remaining,
        boolean achieved,
        LocalDate targetDate,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
