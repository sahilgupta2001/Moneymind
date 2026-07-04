package com.moneymind.analytics.dto;

import java.math.BigDecimal;

public record TrendPointResponse(
        String month, // yyyy-MM
        BigDecimal income,
        BigDecimal expense,
        BigDecimal net
) {}
