package com.moneymind.shared.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Marker interface for all domain events in the system.
 * Implementations carry the data needed to reconstruct what happened.
 */
public interface DomainEvent {
    UUID eventId();
    Instant occurredAt();
    String eventType();
}
