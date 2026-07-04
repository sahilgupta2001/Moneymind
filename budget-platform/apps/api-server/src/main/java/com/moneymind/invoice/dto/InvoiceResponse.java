package com.moneymind.invoice.dto;

import com.moneymind.invoice.entity.InvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record InvoiceResponse(
        Long id,
        String invoiceNumber,
        String customerName,
        LocalDate invoiceDate,
        LocalDate dueDate,
        InvoiceStatus status,
        boolean overdue,
        String notes,
        BigDecimal subtotal,
        BigDecimal taxTotal,
        BigDecimal total,
        List<Item> items,
        LocalDateTime createdAt
) {
    public record Item(
            String description,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal gstRate,
            BigDecimal lineTotal
    ) {}
}
