package com.moneymind.agent.agents;

import com.moneymind.agent.core.Agent;
import com.moneymind.agent.core.AgentContext;
import com.moneymind.agent.core.AgentFinding;
import com.moneymind.agent.core.AgentReport;
import com.moneymind.analytics.dto.SummaryResponse;
import com.moneymind.analytics.service.AnalyticsService;
import com.moneymind.wallet.dto.WalletResponse;
import com.moneymind.wallet.entity.WalletType;
import com.moneymind.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static com.moneymind.agent.agents.AgentMath.*;

/**
 * Looks at asset allocation (Phase 20): how much of net worth sits in investment wallets versus
 * idle cash, and whether the user has an emergency-fund buffer. Recommends building the buffer
 * first and putting clear surplus to work. Observations on the user's own data, not advice on
 * specific securities.
 */
@Component
@RequiredArgsConstructor
public class InvestmentAgent implements Agent {

    private static final int EMERGENCY_MONTHS = 6;

    private final WalletService walletService;
    private final AnalyticsService analyticsService;

    @Override
    public String key() {
        return "investment";
    }

    @Override
    public String displayName() {
        return "Investment Advisor";
    }

    @Override
    public String description() {
        return "Reviews how your net worth is split between investments and idle cash, and your emergency buffer.";
    }

    @Override
    public AgentReport analyze(AgentContext context) {
        Long userId = context.userId();
        List<AgentFinding> findings = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();

        List<WalletResponse> wallets = walletService.list(userId).stream()
                .filter(w -> !w.archived())
                .toList();

        if (wallets.isEmpty()) {
            findings.add(AgentFinding.info("No active wallets",
                    "Add wallets so allocation can be analysed."));
            recommendations.add("Create wallets for your cash and investment accounts to track allocation.");
            return new AgentReport(key(), displayName(), "No wallets to analyse", findings, recommendations);
        }

        BigDecimal netWorth = wallets.stream().map(w -> nz(w.balance()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal invested = wallets.stream()
                .filter(w -> w.type() == WalletType.INVESTMENT)
                .map(w -> nz(w.balance())).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal liquidCash = wallets.stream()
                .filter(w -> w.type() == WalletType.CASH || w.type() == WalletType.BANK)
                .map(w -> nz(w.balance())).reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal investedPct = pct(invested, netWorth);
        findings.add(AgentFinding.info("Net worth",
                "Total across active wallets: " + money(netWorth) + "."));
        findings.add(invested.signum() > 0
                ? AgentFinding.good("Investment allocation",
                    money(invested) + " invested — " + investedPct.toPlainString() + "% of net worth.")
                : AgentFinding.info("No investment allocation",
                    "None of your net worth is in investment-type wallets."));
        if (invested.signum() == 0) {
            recommendations.add("Once your emergency fund is in place, consider an investment account to grow surplus.");
        }

        // Emergency buffer vs ~6 months of this month's expenses.
        LocalDate today = LocalDate.now();
        SummaryResponse summary = analyticsService.summary(
                userId, today.withDayOfMonth(1), today.withDayOfMonth(today.lengthOfMonth()));
        BigDecimal monthlyExpense = nz(summary.expense());
        BigDecimal emergencyTarget = monthlyExpense.multiply(BigDecimal.valueOf(EMERGENCY_MONTHS));

        if (monthlyExpense.signum() <= 0) {
            findings.add(AgentFinding.info("Emergency fund",
                    "No expenses recorded this month, so the buffer target can't be sized yet."));
        } else if (liquidCash.compareTo(emergencyTarget) < 0) {
            findings.add(AgentFinding.warning("Emergency fund below target",
                    "Liquid cash " + money(liquidCash) + " vs ~" + EMERGENCY_MONTHS + "-month target "
                            + money(emergencyTarget) + "."));
            recommendations.add("Build liquid cash toward " + money(emergencyTarget)
                    + " (≈" + EMERGENCY_MONTHS + " months of expenses) before investing more.");
        } else {
            BigDecimal surplus = liquidCash.subtract(emergencyTarget);
            findings.add(AgentFinding.good("Emergency fund covered",
                    "Liquid cash " + money(liquidCash) + " exceeds the ~" + EMERGENCY_MONTHS
                            + "-month target " + money(emergencyTarget) + "."));
            if (surplus.signum() > 0) {
                recommendations.add("You hold " + money(surplus)
                        + " above your emergency target — consider investing part of that surplus.");
            }
        }

        recommendations.add("These are observations on your own balances, not advice on specific investments.");

        String headline = investedPct.toPlainString() + "% of net worth invested, "
                + money(liquidCash) + " in liquid cash";
        return new AgentReport(key(), displayName(), headline, findings, recommendations);
    }
}
