package com.moneymind.document.dto;

import com.moneymind.document.entity.Document;

import java.time.LocalDateTime;

public record DocumentResponse(
        Long id,
        Long transactionId,
        String originalName,
        String contentType,
        long sizeBytes,
        LocalDateTime createdAt
) {
    public static DocumentResponse from(Document d) {
        return new DocumentResponse(
                d.getId(),
                d.getTransactionId(),
                d.getOriginalName(),
                d.getContentType(),
                d.getSizeBytes(),
                d.getCreatedAt());
    }
}
