package com.moneymind.vault.dto;

import com.moneymind.vault.entity.VaultDocType;
import com.moneymind.vault.entity.VaultDocument;

import java.time.LocalDateTime;

public record VaultDocumentResponse(
        Long id,
        VaultDocType docType,
        String label,
        String financialYear,
        String originalName,
        String contentType,
        long sizeBytes,
        LocalDateTime createdAt
) {
    public static VaultDocumentResponse from(VaultDocument d) {
        return new VaultDocumentResponse(
                d.getId(), d.getDocType(), d.getLabel(), d.getFinancialYear(),
                d.getOriginalName(), d.getContentType(), d.getSizeBytes(), d.getCreatedAt());
    }
}
