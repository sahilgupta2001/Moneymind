package com.moneymind.goal.event;

import com.moneymind.shared.events.DomainEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record GoalAchievedEvent(
        UUID eventId,
        Instant occurredAt,
        Long userId,
        Long goalId,
        String goalName,
        BigDecimal targetAmount
) implements DomainEvent {

    public static GoalAchievedEvent of(Long userId, Long goalId, String goalName, BigDecimal targetAmount) {
        return new GoalAchievedEvent(UUID.randomUUID(), Instant.now(), userId, goalId, goalName, targetAmount);
    }

    @Override
    public String eventType() { return "GOAL_ACHIEVED"; }
}
