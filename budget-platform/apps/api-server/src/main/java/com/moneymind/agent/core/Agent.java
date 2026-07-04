package com.moneymind.agent.core;

/**
 * A specialised financial agent (Phase 20 Agent Framework). Each agent owns one domain of
 * advice — budgets, savings, tax, investments — and turns the user's real data into a structured
 * {@link AgentReport}. Agents are plain Spring beans; the {@link AgentRegistry} discovers every
 * implementation automatically, so adding an agent is just adding a class.
 *
 * <p>Analysis is deterministic and self-contained (no LLM, no external calls), which keeps agents
 * fast, testable, and useful even when no API key is set.
 */
public interface Agent {

    /** Stable identifier used in URLs and lookups, e.g. "budget". */
    String key();

    /** Human-friendly name, e.g. "Budget Watchdog". */
    String displayName();

    /** One sentence describing what this agent looks at. */
    String description();

    /** Analyse the user's finances for this agent's domain. */
    AgentReport analyze(AgentContext context);
}
