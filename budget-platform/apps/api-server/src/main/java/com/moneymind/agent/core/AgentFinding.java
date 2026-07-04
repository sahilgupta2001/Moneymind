package com.moneymind.agent.core;

/**
 * A single observation an agent made about the user's finances: a short label, a detail line
 * with the actual figures, and how urgent it is. Findings are deterministic — computed from the
 * user's real data — so they're meaningful even without an LLM.
 */
public record AgentFinding(String label, String detail, Severity severity) {

    public static AgentFinding good(String label, String detail) {
        return new AgentFinding(label, detail, Severity.GOOD);
    }

    public static AgentFinding info(String label, String detail) {
        return new AgentFinding(label, detail, Severity.INFO);
    }

    public static AgentFinding warning(String label, String detail) {
        return new AgentFinding(label, detail, Severity.WARNING);
    }

    public static AgentFinding critical(String label, String detail) {
        return new AgentFinding(label, detail, Severity.CRITICAL);
    }
}
