package com.moneymind.currency.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.auth.entity.User;
import com.moneymind.auth.repository.UserRepository;
import com.moneymind.currency.entity.ExchangeRate;
import com.moneymind.currency.repository.ExchangeRateRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * Unit tests for currency conversion — the math behind multi-currency net worth, cross-currency
 * transfers, and base-currency analytics. Covers identity, direct rate, inverse (1/rate) fallback,
 * and the missing-rate behaviour (throw vs. empty Optional).
 */
@ExtendWith(MockitoExtension.class)
class ExchangeRateServiceTest {

    private static final long USER = 8L;

    @Mock private ExchangeRateRepository exchangeRateRepository;
    @Mock private UserRepository userRepository;
    @InjectMocks private ExchangeRateService service;

    private void directRate(String from, String to, String rate) {
        when(exchangeRateRepository.findByUserIdAndFromCurrencyAndToCurrency(USER, from, to))
                .thenReturn(Optional.of(ExchangeRate.builder()
                        .userId(USER).fromCurrency(from).toCurrency(to).rate(new BigDecimal(rate)).build()));
    }

    private static void assertAmount(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "expected " + expected + " but was " + actual);
    }

    @Test
    void sameCurrencyConvertsToItself() {
        assertAmount("100", service.convert(USER, new BigDecimal("100"), "USD", "USD"));
    }

    @Test
    void directRateMultiplies() {
        directRate("USD", "EUR", "0.90");
        assertAmount("90", service.convert(USER, new BigDecimal("100"), "USD", "EUR"));
    }

    @Test
    void inverseRateIsUsedWhenNoDirectRateExists() {
        when(exchangeRateRepository.findByUserIdAndFromCurrencyAndToCurrency(USER, "USD", "EUR"))
                .thenReturn(Optional.empty());
        directRate("EUR", "USD", "1.25"); // 1 EUR = 1.25 USD => USD->EUR divides by 1.25
        assertAmount("80", service.convert(USER, new BigDecimal("100"), "USD", "EUR"));
    }

    @Test
    void missingRateThrowsOnConvertButReturnsEmptyOnTryConvert() {
        when(exchangeRateRepository.findByUserIdAndFromCurrencyAndToCurrency(USER, "USD", "JPY"))
                .thenReturn(Optional.empty());
        when(exchangeRateRepository.findByUserIdAndFromCurrencyAndToCurrency(USER, "JPY", "USD"))
                .thenReturn(Optional.empty());

        assertThrows(BusinessException.class,
                () -> service.convert(USER, new BigDecimal("100"), "USD", "JPY"));
        assertTrue(service.tryConvert(USER, new BigDecimal("100"), "USD", "JPY").isEmpty());
    }

    @Test
    void convertToBaseUsesTheUsersBaseCurrency() {
        when(userRepository.findById(USER))
                .thenReturn(Optional.of(User.builder().id(USER).email("p@x.io").baseCurrency("EUR").build()));
        directRate("USD", "EUR", "0.90");
        assertAmount("90", service.convertToBase(USER, new BigDecimal("100"), "USD"));
    }
}
