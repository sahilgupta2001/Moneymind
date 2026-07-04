package com.moneymind.paymentimport.dto;

import com.moneymind.paymentimport.entity.ImportSource;
import com.moneymind.paymentimport.entity.PaymentDirection;
import com.moneymind.paymentimport.entity.PendingImport;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** A staged import shown in the Smart Import inbox / parse preview. */
public record PendingImportResponse(
        Long id,
        String rawText,
        BigDecimal amount,
        String currency,
        PaymentDirection direction,
        String merchant,
        LocalDate occurredOn,
        Long suggestedWalletId,
        Long suggestedCategoryId,
        double confidence,
        ImportSource source,
        LocalDateTime createdAt
) {
    public static PendingImportResponse from(PendingImport p) {
        return new PendingImportResponse(
                p.getId(), p.getRawText(), p.getAmount(), p.getCurrency(), p.getDirection(),
                p.getMerchant(), p.getOccurredOn(), p.getSuggestedWalletId(), p.getSuggestedCategoryId(),
                p.getConfidence(), p.getSource(), p.getCreatedAt());
    }
}
