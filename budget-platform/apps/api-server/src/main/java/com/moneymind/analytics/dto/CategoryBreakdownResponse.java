package com.moneymind.analytics.dto;

import java.math.BigDecimal;

public record CategoryBreakdownResponse(
        Long categoryId,
        String categoryName,
        BigDecimal total,
        BigDecimal percentage
) {}
