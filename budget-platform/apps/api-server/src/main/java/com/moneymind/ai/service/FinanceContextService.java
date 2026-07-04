package com.moneymind.ai.service;

import com.moneymind.analytics.dto.CategoryBreakdownResponse;
import com.moneymind.analytics.dto.SummaryResponse;
import com.moneymind.analytics.dto.TrendPointResponse;
import com.moneymind.analytics.service.AnalyticsService;
import com.moneymind.budget.dto.BudgetResponse;
import com.moneymind.budget.service.BudgetService;
import com.moneymind.goal.dto.GoalResponse;
import com.moneymind.goal.service.GoalService;
import com.moneymind.transaction.entity.TransactionType;
import com.moneymind.wallet.dto.WalletResponse;
import com.moneymind.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Builds a compact, plain-text snapshot of a single user's finances to ground the LLM.
 *
 * <p>This is the "retrieval" step of a retrieval-augmented prompt: instead of a vector
 * store (overkill for bounded per-user data), we assemble the user's own aggregates —
 * wallet balances, this-month analytics, budgets, goals, and a 6-month trend — into a
 * small text block. The model answers strictly from this, so it can never see another
 * user's data and never invents figures it wasn't given.
 */
@Service
@RequiredArgsConstructor
public class FinanceContextService {

    private final WalletService walletService;
    private final AnalyticsService analyticsService;
    private final BudgetService budgetService;
    private final GoalService goalService;

    @Transactional(readOnly = true)
    public String buildSnapshot(Long userId) {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate monthEnd = today.withDayOfMonth(today.lengthOfMonth());

        List<WalletResponse> wallets = walletService.list(userId).stream()
                .filter(w -> !w.archived())
                .toList();
        String currency = dominantCurrency(wallets);

        StringBuilder sb = new StringBuilder();
        sb.append("=== MoneyMind financial snapshot (as of ").append(today).append(") ===\n");
        sb.append("Primary currency: ").append(currency).append("\n\n");

        // Wallets
        sb.append("WALLETS (current balances):\n");
        if (wallets.isEmpty()) {
            sb.append("- (no active wallets)\n");
        } else {
            wallets.forEach(w -> sb.append("- ").append(w.name())
                    .append(" [").append(w.type()).append("]: ")
                    .append(money(w.balance())).append(" ").append(w.currency()).append("\n"));
        }
        sb.append("\n");

        // This-month summary
        SummaryResponse summary = analyticsService.summary(userId, monthStart, monthEnd);
        sb.append("THIS MONTH (").append(monthStart).append(" to ").append(monthEnd).append("):\n");
        sb.append("- Income: ").append(money(summary.income())).append(" ").append(currency).append("\n");
        sb.append("- Expenses: ").append(money(summary.expense())).append(" ").append(currency).append("\n");
        sb.append("- Net: ").append(money(summary.net())).append(" ").append(currency).append("\n");
        sb.append("- Savings rate: ").append(money(summary.savingsRate())).append("%\n\n");

        // Top expense categories this month
        List<CategoryBreakdownResponse> topCats = analyticsService
                .byCategory(userId, TransactionType.EXPENSE, monthStart, monthEnd).stream()
                .sorted(Comparator.comparing(CategoryBreakdownResponse::total).reversed())
                .limit(8)
                .toList();
        sb.append("TOP EXPENSE CATEGORIES THIS MONTH:\n");
        if (topCats.isEmpty()) {
            sb.append("- (no expenses recorded this month)\n");
        } else {
            topCats.forEach(c -> sb.append("- ").append(c.categoryName()).append(": ")
                    .append(money(c.total())).append(" ").append(currency)
                    .append(" (").append(money(c.percentage())).append("%)\n"));
        }
        sb.append("\n");

        // Budgets
        List<BudgetResponse> budgets = budgetService.list(userId);
        sb.append("BUDGETS (current period):\n");
        if (budgets.isEmpty()) {
            sb.append("- (no budgets set)\n");
        } else {
            budgets.forEach(b -> sb.append("- ").append(b.categoryName())
                    .append(" (").append(b.period()).append("): spent ")
                    .append(money(b.spent())).append(" of ").append(money(b.amount()))
                    .append(", remaining ").append(money(b.remaining())).append(" ").append(currency)
                    .append(b.remaining().signum() < 0 ? " [OVER BUDGET]" : "").append("\n"));
        }
        sb.append("\n");

        // Goals
        List<GoalResponse> goals = goalService.list(userId);
        sb.append("SAVINGS GOALS:\n");
        if (goals.isEmpty()) {
            sb.append("- (no goals set)\n");
        } else {
            goals.forEach(g -> sb.append("- ").append(g.name()).append(": ")
                    .append(money(g.currentAmount())).append(" of ").append(money(g.targetAmount()))
                    .append(" ").append(currency)
                    .append(" (").append(percent(g.currentAmount(), g.targetAmount())).append("%)")
                    .append(g.achieved() ? " [ACHIEVED]" : "")
                    .append(g.targetDate() != null ? ", target date " + g.targetDate() : "")
                    .append("\n"));
        }
        sb.append("\n");

        // 6-month net trend
        List<TrendPointResponse> trend = analyticsService.trend(userId, 6);
        sb.append("NET CASH FLOW, LAST 6 MONTHS:\n");
        trend.forEach(t -> sb.append("- ").append(t.month())
                .append(": income ").append(money(t.income()))
                .append(", expense ").append(money(t.expense()))
                .append(", net ").append(money(t.net())).append("\n"));

        return sb.toString();
    }

    private static String dominantCurrency(List<WalletResponse> wallets) {
        return wallets.stream()
                .collect(Collectors.groupingBy(WalletResponse::currency, Collectors.counting()))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("the account currency");
    }

    private static String money(BigDecimal v) {
        if (v == null) {
            return "0";
        }
        return String.format("%,.2f", v.doubleValue());
    }

    private static String percent(BigDecimal part, BigDecimal whole) {
        if (whole == null || whole.signum() <= 0) {
            return "0";
        }
        return money(part.multiply(BigDecimal.valueOf(100)).divide(whole, 2, java.math.RoundingMode.HALF_UP));
    }
}
