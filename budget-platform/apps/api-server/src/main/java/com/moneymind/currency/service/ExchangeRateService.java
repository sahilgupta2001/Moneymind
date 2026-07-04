package com.moneymind.currency.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.auth.repository.UserRepository;
import com.moneymind.currency.dto.ExchangeRateRequest;
import com.moneymind.currency.dto.ExchangeRateResponse;
import com.moneymind.currency.entity.ExchangeRate;
import com.moneymind.currency.repository.ExchangeRateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

/**
 * Owns user-maintained exchange rates and the currency-conversion logic that
 * the rest of the app uses to express mixed-currency money in a single base currency.
 */
@Service
@RequiredArgsConstructor
public class ExchangeRateService {

    /** Money is rounded to 4 dp after conversion — matches the precision of stored amounts/balances. */
    private static final int MONEY_SCALE = 4;
    /** Inverse-rate division needs headroom before the final money rounding. */
    private static final int RATE_SCALE = 12;

    private final ExchangeRateRepository exchangeRateRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public String baseCurrency(Long userId) {
        return userRepository.findById(userId)
                .map(u -> u.getBaseCurrency())
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }

    @Transactional(readOnly = true)
    public List<ExchangeRateResponse> list(Long userId) {
        return exchangeRateRepository.findByUserIdOrderByFromCurrencyAscToCurrencyAsc(userId).stream()
                .map(ExchangeRateResponse::from)
                .toList();
    }

    /** Creates the rate, or overwrites the existing rate for the same currency pair. */
    @Transactional
    public ExchangeRateResponse upsert(Long userId, ExchangeRateRequest request) {
        String from = normalize(request.fromCurrency());
        String to = normalize(request.toCurrency());
        if (from.equals(to)) {
            throw new BusinessException("From and to currencies must differ", HttpStatus.BAD_REQUEST);
        }
        ExchangeRate rate = exchangeRateRepository
                .findByUserIdAndFromCurrencyAndToCurrency(userId, from, to)
                .orElseGet(() -> ExchangeRate.builder()
                        .userId(userId).fromCurrency(from).toCurrency(to).build());
        rate.setRate(request.rate());
        return ExchangeRateResponse.from(exchangeRateRepository.save(rate));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        ExchangeRate rate = exchangeRateRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Exchange rate", id));
        exchangeRateRepository.delete(rate);
    }

    // --- conversion -------------------------------------------------------

    /** Converts {@code amount} from one currency to another, throwing if no rate path exists. */
    @Transactional(readOnly = true)
    public BigDecimal convert(Long userId, BigDecimal amount, String from, String to) {
        return tryConvert(userId, amount, from, to).orElseThrow(() -> new BusinessException(
                "No exchange rate for " + normalize(from) + " → " + normalize(to)
                        + ". Add one under Exchange Rates first.", HttpStatus.BAD_REQUEST));
    }

    /** Converts {@code amount} into the user's base currency, throwing if no rate path exists. */
    @Transactional(readOnly = true)
    public BigDecimal convertToBase(Long userId, BigDecimal amount, String from) {
        return convert(userId, amount, from, baseCurrency(userId));
    }

    /**
     * Best-effort conversion that returns empty (rather than throwing) when no rate is available.
     * Uses a direct rate if present, otherwise the inverse pair (1 / rate). Same-currency is identity.
     */
    @Transactional(readOnly = true)
    public Optional<BigDecimal> tryConvert(Long userId, BigDecimal amount, String from, String to) {
        String f = normalize(from);
        String t = normalize(to);
        if (f.equals(t)) {
            return Optional.of(amount.setScale(MONEY_SCALE, RoundingMode.HALF_UP));
        }
        Optional<ExchangeRate> direct = exchangeRateRepository
                .findByUserIdAndFromCurrencyAndToCurrency(userId, f, t);
        if (direct.isPresent()) {
            return Optional.of(amount.multiply(direct.get().getRate())
                    .setScale(MONEY_SCALE, RoundingMode.HALF_UP));
        }
        Optional<ExchangeRate> inverse = exchangeRateRepository
                .findByUserIdAndFromCurrencyAndToCurrency(userId, t, f);
        if (inverse.isPresent() && inverse.get().getRate().signum() > 0) {
            return Optional.of(amount.divide(inverse.get().getRate(), RATE_SCALE, RoundingMode.HALF_UP)
                    .setScale(MONEY_SCALE, RoundingMode.HALF_UP));
        }
        return Optional.empty();
    }

    private static String normalize(String currency) {
        return currency == null ? "" : currency.trim().toUpperCase();
    }
}
