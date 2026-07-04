package com.moneymind.asset.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FixedAssetRequest(
        @NotBlank @Size(max = 150) String name,
        @NotNull @Positive BigDecimal cost,
        @NotNull LocalDate purchaseDate,
        @Positive int usefulLifeYears,
        @PositiveOrZero BigDecimal salvageValue
) {}
