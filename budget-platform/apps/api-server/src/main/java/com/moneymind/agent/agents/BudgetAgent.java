package com.moneymind.agent.agents;

import com.moneymind.agent.core.Agent;
import com.moneymind.agent.core.AgentContext;
import com.moneymind.agent.core.AgentFinding;
import com.moneymind.agent.core.AgentReport;
import com.moneymind.budget.dto.BudgetResponse;
import com.moneymind.budget.service.BudgetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static com.moneymind.agent.agents.AgentMath.*;

/**
 * Watches the user's budgets (Phase 20): flags categories that are over limit or close to it,
 * and recommends where to pull back. Pure rule-based analysis over {@link BudgetService}.
 */
@Component
@RequiredArgsConstructor
public class BudgetAgent implements Agent {

    private static final BigDecimal NEAR_LIMIT_PCT = BigDecimal.valueOf(80);

    private final BudgetService budgetService;

    @Override
    public String key() {
        return "budget";
    }

    @Override
    public String displayName() {
        return "Budget Watchdog";
    }

    @Override
    public String description() {
        return "Monitors your category budgets for overspending and near-limit warnings.";
    }

    @Override
    public AgentReport analyze(AgentContext context) {
        List<BudgetResponse> budgets = budgetService.list(context.userId());
        List<AgentFinding> findings = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();

        if (budgets.isEmpty()) {
            findings.add(AgentFinding.info("No budgets set",
                    "You have no category budgets yet, so spending isn't being tracked against limits."));
            recommendations.add("Set budgets for your top spending categories to get overspend alerts.");
            return new AgentReport(key(), displayName(),
                    "No budgets set up yet", findings, recommendations);
        }

        int over = 0;
        int near = 0;
        for (BudgetResponse b : budgets) {
            BigDecimal usedPct = pct(b.spent(), b.amount());
            if (nz(b.remaining()).signum() < 0) {
                over++;
                findings.add(AgentFinding.critical("Over budget: " + b.categoryName(),
                        "Spent " + money(b.spent()) + " of " + money(b.amount())
                                + " (" + usedPct.toPlainString() + "%), over by " + money(nz(b.remaining()).abs()) + "."));
                recommendations.add("Cut back on " + b.categoryName()
                        + " — you're " + money(nz(b.remaining()).abs()) + " over the limit.");
            } else if (usedPct.compareTo(NEAR_LIMIT_PCT) >= 0) {
                near++;
                findings.add(AgentFinding.warning("Near limit: " + b.categoryName(),
                        "Spent " + money(b.spent()) + " of " + money(b.amount())
                                + " (" + usedPct.toPlainString() + "%), " + money(b.remaining()) + " left."));
            } else {
                findings.add(AgentFinding.good("On track: " + b.categoryName(),
                        "Spent " + money(b.spent()) + " of " + money(b.amount())
                                + " (" + usedPct.toPlainString() + "%)."));
            }
        }

        if (over == 0 && near == 0) {
            recommendations.add("All budgets are comfortably on track — keep it up.");
        } else if (near > 0) {
            recommendations.add(near + " budget(s) are above 80% used; slow spending there for the rest of the period.");
        }

        String headline = over + " over budget, " + near + " near limit, of " + budgets.size() + " budgets";
        return new AgentReport(key(), displayName(), headline, findings, recommendations);
    }
}
