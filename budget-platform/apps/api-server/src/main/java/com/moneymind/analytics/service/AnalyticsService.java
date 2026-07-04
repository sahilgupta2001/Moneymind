package com.moneymind.analytics.service;

import com.moneymind.analytics.dto.CategoryBreakdownResponse;
import com.moneymind.analytics.dto.SummaryResponse;
import com.moneymind.analytics.dto.TrendPointResponse;
import com.moneymind.analytics.repository.AnalyticsRepository;
import com.moneymind.analytics.repository.AnalyticsRepository.CategoryCurrencyTotal;
import com.moneymind.analytics.repository.AnalyticsRepository.CurrencyTotal;
import com.moneymind.category.entity.Category;
import com.moneymind.category.repository.CategoryRepository;
import com.moneymind.currency.service.ExchangeRateService;
import com.moneymind.transaction.entity.TransactionType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * All monetary aggregates are expressed in the user's base currency: each per-currency
 * slice returned by the repository is converted before being combined.
 */
@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final AnalyticsRepository analyticsRepository;
    private final CategoryRepository categoryRepository;
    private final ExchangeRateService exchangeRateService;

    @Transactional(readOnly = true)
    public SummaryResponse summary(Long userId, LocalDate from, LocalDate to) {
        String base = exchangeRateService.baseCurrency(userId);
        BigDecimal income = sumInBase(userId, base, analyticsRepository.sumByTypeAndCurrency(userId, TransactionType.INCOME, from, to));
        BigDecimal expense = sumInBase(userId, base, analyticsRepository.sumByTypeAndCurrency(userId, TransactionType.EXPENSE, from, to));
        BigDecimal net = income.subtract(expense);
        BigDecimal savingsRate = percent(net, income);
        return new SummaryResponse(from, to, income, expense, net, savingsRate);
    }

    @Transactional(readOnly = true)
    public List<CategoryBreakdownResponse> byCategory(Long userId, TransactionType type, LocalDate from, LocalDate to) {
        String base = exchangeRateService.baseCurrency(userId);
        Map<Long, BigDecimal> byCategory = new HashMap<>();
        for (CategoryCurrencyTotal r : analyticsRepository.sumByCategoryAndCurrency(userId, type, from, to)) {
            byCategory.merge(r.getCategoryId(), toBase(userId, base, r.getCurrency(), nz(r.getTotal())), BigDecimal::add);
        }
        BigDecimal total = byCategory.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return byCategory.entrySet().stream()
                .sorted(Map.Entry.<Long, BigDecimal>comparingByValue().reversed())
                .map(e -> new CategoryBreakdownResponse(
                        e.getKey(),
                        categoryName(userId, e.getKey()),
                        e.getValue(),
                        percent(e.getValue(), total)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TrendPointResponse> trend(Long userId, int months) {
        String base = exchangeRateService.baseCurrency(userId);
        List<TrendPointResponse> points = new ArrayList<>();
        YearMonth current = YearMonth.now();
        for (int i = months - 1; i >= 0; i--) {
            YearMonth ym = current.minusMonths(i);
            LocalDate from = ym.atDay(1);
            LocalDate to = ym.atEndOfMonth();
            BigDecimal income = sumInBase(userId, base, analyticsRepository.sumByTypeAndCurrency(userId, TransactionType.INCOME, from, to));
            BigDecimal expense = sumInBase(userId, base, analyticsRepository.sumByTypeAndCurrency(userId, TransactionType.EXPENSE, from, to));
            points.add(new TrendPointResponse(ym.toString(), income, expense, income.subtract(expense)));
        }
        return points;
    }

    /** Sums per-currency totals after converting each into the base currency. */
    private BigDecimal sumInBase(Long userId, String base, List<CurrencyTotal> rows) {
        BigDecimal total = BigDecimal.ZERO;
        for (CurrencyTotal r : rows) {
            total = total.add(toBase(userId, base, r.getCurrency(), nz(r.getTotal())));
        }
        return total;
    }

    /** Converts to base; if no rate path exists the raw amount is kept (better than dropping the figure). */
    private BigDecimal toBase(Long userId, String base, String currency, BigDecimal amount) {
        return exchangeRateService.tryConvert(userId, amount, currency, base).orElse(amount);
    }

    private String categoryName(Long userId, Long categoryId) {
        if (categoryId == null) {
            return "Uncategorized";
        }
        return categoryRepository.findByIdAndUserId(categoryId, userId)
                .map(Category::getName)
                .orElse("Unknown");
    }

    /** Percentage of {@code part} relative to {@code whole}, 0 when whole is non-positive. */
    private static BigDecimal percent(BigDecimal part, BigDecimal whole) {
        if (whole == null || whole.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return part.divide(whole, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
