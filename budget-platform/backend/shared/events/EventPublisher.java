package com.moneymind.shared.events;

/**
 * Contract for publishing domain events. Implementations may dispatch
 * synchronously (Spring ApplicationEventPublisher) or asynchronously (Kafka, RabbitMQ).
 */
public interface EventPublisher {
    void publish(DomainEvent event);
}
