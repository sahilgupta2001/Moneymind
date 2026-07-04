package com.moneymind.shared.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Marker interface for all internal domain events.
 * Implementations are plain records — they carry only the data needed
 * to reconstruct what happened. Spring's ApplicationEventPublisher
 * dispatches them synchronously within the same transaction.
 */
public interface DomainEvent {
    UUID eventId();
    Instant occurredAt();
    String eventType();
    Long userId();
}
