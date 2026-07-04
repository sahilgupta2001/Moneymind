package com.moneymind.inventory.dto;

import com.moneymind.inventory.entity.StockItem;

import java.math.BigDecimal;

public record StockItemResponse(
        Long id,
        String name,
        String sku,
        String unit,
        BigDecimal quantity,
        BigDecimal unitCost,
        BigDecimal value
) {
    public static StockItemResponse from(StockItem s) {
        return new StockItemResponse(s.getId(), s.getName(), s.getSku(), s.getUnit(),
                s.getQuantity(), s.getUnitCost(),
                s.getQuantity().multiply(s.getUnitCost()).setScale(2, java.math.RoundingMode.HALF_UP));
    }
}
