package com.moneymind.agent.agents;

import com.moneymind.agent.core.Agent;
import com.moneymind.agent.core.AgentContext;
import com.moneymind.agent.core.AgentFinding;
import com.moneymind.agent.core.AgentReport;
import com.moneymind.analytics.dto.CategoryBreakdownResponse;
import com.moneymind.analytics.dto.SummaryResponse;
import com.moneymind.analytics.service.AnalyticsService;
import com.moneymind.transaction.entity.TransactionType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.moneymind.agent.agents.AgentMath.*;

/**
 * Gives a rough, educational tax picture (Phase 20): estimates a sensible amount to set aside
 * from year-to-date income and flags expense categories that often qualify as deductions, so the
 * user can keep records (Phase 11 receipts) ready. Explicitly not regulated tax advice.
 */
@Component
@RequiredArgsConstructor
public class TaxAgent implements Agent {

    /** A simple flat set-aside heuristic — deliberately conservative, not a real tax calculation. */
    private static final BigDecimal SET_ASIDE_RATE = BigDecimal.valueOf(0.20);

    /** Category-name keywords commonly associated with deductible spending in many jurisdictions. */
    private static final Set<String> DEDUCTIBLE_HINTS = Set.of(
            "charity", "donation", "medical", "health", "education", "tuition",
            "mortgage", "interest", "insurance", "retirement");

    private final AnalyticsService analyticsService;

    @Override
    public String key() {
        return "tax";
    }

    @Override
    public String displayName() {
        return "Tax Estimator";
    }

    @Override
    public String description() {
        return "Estimates a tax set-aside from year-to-date income and flags potentially deductible spending.";
    }

    @Override
    public AgentReport analyze(AgentContext context) {
        Long userId = context.userId();
        LocalDate today = LocalDate.now();
        LocalDate yearStart = today.withDayOfYear(1);

        List<AgentFinding> findings = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();

        SummaryResponse ytd = analyticsService.summary(userId, yearStart, today);
        BigDecimal income = nz(ytd.income());
        BigDecimal setAside = income.multiply(SET_ASIDE_RATE);

        findings.add(AgentFinding.info("Year-to-date income",
                "Recorded income since " + yearStart + ": " + money(income) + "."));

        if (income.signum() > 0) {
            findings.add(AgentFinding.warning("Suggested tax set-aside",
                    "As a rough guide, consider setting aside ~20% (" + money(setAside) + ") for taxes."));
            recommendations.add("Park about " + money(setAside)
                    + " in a separate wallet/savings goal so a tax bill doesn't catch you short.");
        } else {
            findings.add(AgentFinding.info("No income recorded yet",
                    "No income recorded this year, so there's nothing to estimate against."));
        }

        List<CategoryBreakdownResponse> expenses =
                analyticsService.byCategory(userId, TransactionType.EXPENSE, yearStart, today);
        int flagged = 0;
        for (CategoryBreakdownResponse c : expenses) {
            String name = c.categoryName() == null ? "" : c.categoryName().toLowerCase();
            if (DEDUCTIBLE_HINTS.stream().anyMatch(name::contains)) {
                flagged++;
                findings.add(AgentFinding.info("Possibly deductible: " + c.categoryName(),
                        "Spent " + money(c.total()) + " YTD — may qualify for a deduction; keep receipts."));
            }
        }
        if (flagged > 0) {
            recommendations.add("Attach receipts (Documents) to your " + flagged
                    + " potentially deductible categories so you can substantiate them.");
        }
        recommendations.add("This is a rough estimate, not tax advice — confirm with a qualified professional.");

        String headline = income.signum() > 0
                ? "Est. set-aside ~" + money(setAside) + " on " + money(income) + " YTD income"
                : "No income recorded year-to-date";
        return new AgentReport(key(), displayName(), headline, findings, recommendations);
    }
}
