package com.moneymind.currency.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ExchangeRateRequest(
        @NotBlank @Size(min = 3, max = 3) String fromCurrency,
        @NotBlank @Size(min = 3, max = 3) String toCurrency,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal rate
) {}
