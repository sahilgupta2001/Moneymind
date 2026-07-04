package com.moneymind.recurring.entity;

import java.time.LocalDate;

/** How often a recurring transaction repeats. {@code intervalCount} multiplies the unit. */
public enum RecurrenceFrequency {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY;

    /** Returns {@code from} advanced by {@code intervalCount} units of this frequency. */
    public LocalDate advance(LocalDate from, int intervalCount) {
        return switch (this) {
            case DAILY -> from.plusDays(intervalCount);
            case WEEKLY -> from.plusWeeks(intervalCount);
            case MONTHLY -> from.plusMonths(intervalCount);
            case YEARLY -> from.plusYears(intervalCount);
        };
    }
}
