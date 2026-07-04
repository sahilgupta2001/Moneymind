package com.moneymind.inventory.dto;

import java.math.BigDecimal;
import java.util.List;

public record InventorySummaryResponse(
        List<StockItemResponse> items,
        int itemCount,
        BigDecimal totalValue
) {}
