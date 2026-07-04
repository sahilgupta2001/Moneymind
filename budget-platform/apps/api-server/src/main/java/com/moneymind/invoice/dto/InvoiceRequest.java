package com.moneymind.invoice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record InvoiceRequest(
        @NotBlank @Size(max = 200) String customerName,
        @NotNull LocalDate invoiceDate,
        LocalDate dueDate,
        @Size(max = 500) String notes,
        @NotEmpty List<Item> items
) {
    public record Item(
            @NotBlank @Size(max = 300) String description,
            @PositiveOrZero BigDecimal quantity,
            @PositiveOrZero BigDecimal unitPrice,
            @PositiveOrZero BigDecimal gstRate
    ) {}
}
