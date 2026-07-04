package com.moneymind.currency.dto;

import com.moneymind.currency.entity.ExchangeRate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ExchangeRateResponse(
        Long id,
        String fromCurrency,
        String toCurrency,
        BigDecimal rate,
        LocalDateTime updatedAt
) {
    public static ExchangeRateResponse from(ExchangeRate r) {
        return new ExchangeRateResponse(
                r.getId(), r.getFromCurrency(), r.getToCurrency(), r.getRate(), r.getUpdatedAt());
    }
}
