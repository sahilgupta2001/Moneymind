package com.moneymind.currency.service;

import com.moneymind.currency.dto.NetWorthResponse;
import com.moneymind.currency.dto.NetWorthResponse.CurrencyBalance;
import com.moneymind.wallet.entity.Wallet;
import com.moneymind.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Computes the user's net worth across all (non-archived) wallets, converting every
 * balance into the base currency. Currencies that have no rate path are reported
 * separately rather than silently dropped or causing the whole call to fail.
 */
@Service
@RequiredArgsConstructor
public class CurrencyService {

    private final WalletRepository walletRepository;
    private final ExchangeRateService exchangeRateService;

    @Transactional(readOnly = true)
    public NetWorthResponse netWorth(Long userId) {
        String base = exchangeRateService.baseCurrency(userId);

        // Sum balances per currency (stable, alphabetical order via TreeMap).
        Map<String, BigDecimal> byCurrency = new TreeMap<>();
        for (Wallet w : walletRepository.findByUserIdOrderByCreatedAtAsc(userId)) {
            if (w.isArchived()) {
                continue;
            }
            byCurrency.merge(w.getCurrency(), w.getBalance(), BigDecimal::add);
        }

        BigDecimal total = BigDecimal.ZERO;
        List<CurrencyBalance> breakdown = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> e : byCurrency.entrySet()) {
            String currency = e.getKey();
            BigDecimal balance = e.getValue();
            Optional<BigDecimal> inBase = exchangeRateService.tryConvert(userId, balance, currency, base);
            if (inBase.isPresent()) {
                total = total.add(inBase.get());
                breakdown.add(new CurrencyBalance(currency, balance, inBase.get(), true));
            } else {
                breakdown.add(new CurrencyBalance(currency, balance, null, false));
                missing.add(currency);
            }
        }
        return new NetWorthResponse(base, total, breakdown, missing);
    }
}
