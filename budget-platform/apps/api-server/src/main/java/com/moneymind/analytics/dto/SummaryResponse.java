package com.moneymind.analytics.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SummaryResponse(
        LocalDate from,
        LocalDate to,
        BigDecimal income,
        BigDecimal expense,
        BigDecimal net,
        BigDecimal savingsRate
) {}
