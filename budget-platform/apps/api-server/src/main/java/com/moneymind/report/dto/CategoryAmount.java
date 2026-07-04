package com.moneymind.report.dto;

import java.math.BigDecimal;

public record CategoryAmount(
        String categoryName,
        BigDecimal total
) {}
