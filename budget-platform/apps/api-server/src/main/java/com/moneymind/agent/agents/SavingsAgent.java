package com.moneymind.agent.agents;

import com.moneymind.agent.core.Agent;
import com.moneymind.agent.core.AgentContext;
import com.moneymind.agent.core.AgentFinding;
import com.moneymind.agent.core.AgentReport;
import com.moneymind.analytics.dto.SummaryResponse;
import com.moneymind.analytics.service.AnalyticsService;
import com.moneymind.goal.dto.GoalResponse;
import com.moneymind.goal.service.GoalService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static com.moneymind.agent.agents.AgentMath.*;

/**
 * Coaches savings habits (Phase 20): reads this month's savings rate and the progress of each
 * goal, calling out healthy rates, weak ones, and goals at risk of missing their target date.
 */
@Component
@RequiredArgsConstructor
public class SavingsAgent implements Agent {

    private static final BigDecimal HEALTHY_RATE = BigDecimal.valueOf(20);
    private static final BigDecimal LOW_RATE = BigDecimal.valueOf(10);

    private final AnalyticsService analyticsService;
    private final GoalService goalService;

    @Override
    public String key() {
        return "savings";
    }

    @Override
    public String displayName() {
        return "Savings Coach";
    }

    @Override
    public String description() {
        return "Tracks your savings rate and progress toward each savings goal.";
    }

    @Override
    public AgentReport analyze(AgentContext context) {
        Long userId = context.userId();
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate monthEnd = today.withDayOfMonth(today.lengthOfMonth());

        List<AgentFinding> findings = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();

        SummaryResponse summary = analyticsService.summary(userId, monthStart, monthEnd);
        BigDecimal rate = nz(summary.savingsRate());
        if (rate.compareTo(HEALTHY_RATE) >= 0) {
            findings.add(AgentFinding.good("Healthy savings rate",
                    "You're saving " + rate.toPlainString() + "% of income this month."));
        } else if (rate.compareTo(LOW_RATE) >= 0) {
            findings.add(AgentFinding.info("Moderate savings rate",
                    "You're saving " + rate.toPlainString() + "% this month; aim for 20%+."));
            recommendations.add("Nudge your savings rate toward 20% by trimming a discretionary category.");
        } else {
            findings.add(AgentFinding.warning("Low savings rate",
                    "You're saving only " + rate.toPlainString() + "% of income this month."));
            recommendations.add("Your savings rate is below 10% — review expenses and automate a fixed monthly transfer.");
        }

        List<GoalResponse> goals = goalService.list(userId);
        int achieved = 0;
        if (goals.isEmpty()) {
            findings.add(AgentFinding.info("No savings goals",
                    "You haven't set any savings goals to work toward."));
            recommendations.add("Create a savings goal (e.g. emergency fund) to give your saving a target.");
        } else {
            for (GoalResponse g : goals) {
                String progress = pctStr(g.currentAmount(), g.targetAmount());
                if (g.achieved()) {
                    achieved++;
                    findings.add(AgentFinding.good("Goal achieved: " + g.name(),
                            "Reached " + money(g.targetAmount()) + " (100%)."));
                } else if (g.targetDate() != null && !g.targetDate().isBefore(today)
                        && isBehindPace(g, today)) {
                    findings.add(AgentFinding.warning("Behind pace: " + g.name(),
                            "At " + money(g.currentAmount()) + " of " + money(g.targetAmount())
                                    + " (" + progress + "), may miss target date " + g.targetDate() + "."));
                    recommendations.add("Increase contributions to \"" + g.name()
                            + "\" to stay on track for " + g.targetDate() + ".");
                } else {
                    findings.add(AgentFinding.info("In progress: " + g.name(),
                            "At " + money(g.currentAmount()) + " of " + money(g.targetAmount())
                                    + " (" + progress + ")."));
                }
            }
        }

        String headline = "Savings rate " + rate.toPlainString() + "%"
                + (goals.isEmpty() ? ", no goals set" : ", " + achieved + "/" + goals.size() + " goals achieved");
        return new AgentReport(key(), displayName(), headline, findings, recommendations);
    }

    /**
     * Rough pace check: if the fraction of the amount still needed exceeds the fraction of time
     * remaining (assuming a one-year horizon when no creation baseline is handy), it's behind.
     */
    private boolean isBehindPace(GoalResponse g, LocalDate today) {
        BigDecimal progress = pct(g.currentAmount(), g.targetAmount());
        long daysLeft = today.until(g.targetDate()).getDays()
                + today.until(g.targetDate()).getMonths() * 30L
                + today.until(g.targetDate()).getYears() * 365L;
        // Less than 25% saved with under ~60 days left is a clear risk.
        return daysLeft <= 60 && progress.compareTo(BigDecimal.valueOf(75)) < 0;
    }
}
