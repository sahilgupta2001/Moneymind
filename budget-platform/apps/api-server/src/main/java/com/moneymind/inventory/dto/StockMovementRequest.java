package com.moneymind.inventory.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/** Stock movement. For IN, unitCost is the purchase rate (drives weighted-average cost). */
public record StockMovementRequest(
        @NotNull MovementType type,
        @NotNull @Positive BigDecimal quantity,
        @PositiveOrZero BigDecimal unitCost
) {
    public enum MovementType { IN, OUT }
}
