package com.moneymind.gst2b.dto;

import com.moneymind.gst2b.entity.Gst2bEntry;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Gst2bResponse(
        Long id,
        String supplierName,
        String gstin,
        String invoiceNumber,
        LocalDate invoiceDate,
        BigDecimal taxableValue,
        BigDecimal gstAmount,
        boolean matched
) {
    public static Gst2bResponse from(Gst2bEntry e) {
        return new Gst2bResponse(e.getId(), e.getSupplierName(), e.getGstin(), e.getInvoiceNumber(),
                e.getInvoiceDate(), e.getTaxableValue(), e.getGstAmount(), e.isMatched());
    }
}
