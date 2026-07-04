package com.moneymind.currency.repository;

import com.moneymind.currency.entity.ExchangeRate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExchangeRateRepository extends JpaRepository<ExchangeRate, Long> {

    List<ExchangeRate> findByUserIdOrderByFromCurrencyAscToCurrencyAsc(Long userId);

    Optional<ExchangeRate> findByUserIdAndFromCurrencyAndToCurrency(
            Long userId, String fromCurrency, String toCurrency);

    Optional<ExchangeRate> findByIdAndUserId(Long id, Long userId);
}
