package com.moneymind.budget.event;

import com.moneymind.shared.events.DomainEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BudgetExceededEvent(
        UUID eventId,
        Instant occurredAt,
        Long userId,
        Long budgetId,
        Long categoryId,
        String categoryName,
        BigDecimal spent,
        BigDecimal limit
) implements DomainEvent {

    public static BudgetExceededEvent of(Long userId, Long budgetId,
            Long categoryId, String categoryName, BigDecimal spent, BigDecimal limit) {
        return new BudgetExceededEvent(
                UUID.randomUUID(), Instant.now(),
                userId, budgetId, categoryId, categoryName, spent, limit);
    }

    @Override
    public String eventType() { return "BUDGET_EXCEEDED"; }
}
