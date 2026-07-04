package com.moneymind.transaction.event;

import com.moneymind.shared.events.DomainEvent;
import com.moneymind.transaction.entity.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionUpdatedEvent(
        UUID eventId,
        Instant occurredAt,
        Long userId,
        Long transactionId,
        TransactionType type,
        BigDecimal amount,
        Long walletId,
        Long categoryId,
        LocalDate transactionDate
) implements DomainEvent {

    public static TransactionUpdatedEvent of(Long userId, Long transactionId,
            TransactionType type, BigDecimal amount, Long walletId,
            Long categoryId, LocalDate transactionDate) {
        return new TransactionUpdatedEvent(
                UUID.randomUUID(), Instant.now(),
                userId, transactionId, type, amount, walletId, categoryId, transactionDate);
    }

    @Override
    public String eventType() { return "TRANSACTION_UPDATED"; }
}
