package com.moneymind.shared.events;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Synchronous in-process implementation backed by Spring's ApplicationEventPublisher.
 * Events are dispatched within the caller's transaction — listeners run before commit.
 * Replace this class (or add a second bean) for async/message-broker dispatch.
 */
@Component
@RequiredArgsConstructor
public class SpringEventPublisher implements EventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;

    @Override
    public void publish(DomainEvent event) {
        applicationEventPublisher.publishEvent(event);
    }
}
