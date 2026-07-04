package com.moneymind.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record StockItemRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 60) String sku,
        @Size(max = 20) String unit,
        @PositiveOrZero BigDecimal quantity,
        @PositiveOrZero BigDecimal unitCost
) {}
