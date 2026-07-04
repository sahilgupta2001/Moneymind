package com.moneymind.paymentimport.service;

import com.moneymind.paymentimport.entity.PaymentDirection;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Structured fields extracted from a free-text payment message.
 * {@code amount} is null when nothing usable could be parsed.
 */
public record ParsedPayment(
        BigDecimal amount,
        String currency,
        PaymentDirection direction,
        String merchant,
        LocalDate occurredOn,
        double confidence
) {}
