package com.moneymind.shared.events;

/**
 * Contract for publishing domain events.
 * Current implementation dispatches synchronously via Spring's
 * ApplicationEventPublisher. A future implementation can swap in
 * Kafka or RabbitMQ without changing any of the callers.
 */
public interface EventPublisher {
    void publish(DomainEvent event);
}
