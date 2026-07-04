package com.moneymind.asset.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A fixed asset with its straight-line depreciation computed as of today. */
public record FixedAssetResponse(
        Long id,
        String name,
        BigDecimal cost,
        LocalDate purchaseDate,
        int usefulLifeYears,
        BigDecimal salvageValue,
        BigDecimal annualDepreciation,
        BigDecimal accumulatedDepreciation,
        BigDecimal bookValue
) {}
