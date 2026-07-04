package com.moneymind.agent.core;

import java.util.List;

/**
 * The output of one agent run: a one-line headline, the findings behind it, and concrete
 * recommendations. This is the structured, LLM-free product of the framework — the advisor
 * narrative (when used) is generated separately on top of these reports.
 */
public record AgentReport(
        String agentKey,
        String displayName,
        String headline,
        List<AgentFinding> findings,
        List<String> recommendations) {
}
