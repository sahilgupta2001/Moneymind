package com.moneymind.agent.core;

import com.moneymind.aigateway.llm.LlmResponse;
import com.moneymind.aigateway.service.AiGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Runs agents (Phase 20). It resolves agents from the {@link AgentRegistry}, executes their
 * deterministic analysis, and — for the combined "advice" view — synthesises an action plan by
 * grounding the Phase 18 {@link AiGateway} on every agent's findings. The structured reports
 * stand on their own with no LLM; the narrative is an optional layer on top.
 */
@Service
@RequiredArgsConstructor
public class AgentExecutionFramework {

    private final AgentRegistry registry;
    private final AiGateway aiGateway;

    @Transactional(readOnly = true)
    public AgentReport run(Long userId, String agentKey) {
        return registry.require(agentKey).analyze(new AgentContext(userId));
    }

    @Transactional(readOnly = true)
    public List<AgentReport> runAll(Long userId) {
        AgentContext ctx = new AgentContext(userId);
        return registry.all().stream().map(a -> a.analyze(ctx)).toList();
    }

    /**
     * Runs every agent, then asks the active LLM provider to weave their findings into a single
     * prioritised action plan. Works without an API key (the echo provider acknowledges the
     * grounding); with a key it returns a real synthesis from Claude.
     */
    @Transactional(readOnly = true)
    public AdvisorResult advise(Long userId) {
        List<AgentReport> reports = runAll(userId);
        String grounding = renderGrounding(reports);
        LlmResponse response = aiGateway.generate(
                List.of(grounding),
                "Based on the agent findings above, give me a short, prioritised action plan "
                        + "(top 3-5 steps) for my finances. Be specific and reference the figures.");
        return new AdvisorResult(reports, response.content(),
                aiGateway.activeProvider().name(), response.model());
    }

    /** Flattens all agent reports into one grounding block for the advisor synthesis. */
    private String renderGrounding(List<AgentReport> reports) {
        StringBuilder sb = new StringBuilder("=== FINANCIAL AGENT FINDINGS ===");
        for (AgentReport r : reports) {
            sb.append("\n\n## ").append(r.displayName()).append(" — ").append(r.headline());
            for (AgentFinding f : r.findings()) {
                sb.append("\n- [").append(f.severity()).append("] ")
                        .append(f.label()).append(": ").append(f.detail());
            }
            if (!r.recommendations().isEmpty()) {
                sb.append("\n  Recommendations:");
                for (String rec : r.recommendations()) {
                    sb.append("\n  * ").append(rec);
                }
            }
        }
        return sb.toString();
    }

    /** Combined advisor output: every agent's report plus an LLM-synthesised action plan. */
    public record AdvisorResult(
            List<AgentReport> reports, String actionPlan, String provider, String model) {
    }
}
