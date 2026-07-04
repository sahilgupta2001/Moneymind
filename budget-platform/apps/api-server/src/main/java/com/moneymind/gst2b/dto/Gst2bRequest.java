package com.moneymind.gst2b.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Gst2bRequest(
        @NotBlank @Size(max = 200) String supplierName,
        @Size(max = 20) String gstin,
        @Size(max = 40) String invoiceNumber,
        LocalDate invoiceDate,
        @PositiveOrZero BigDecimal taxableValue,
        @PositiveOrZero BigDecimal gstAmount
) {}
