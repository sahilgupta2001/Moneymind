package com.moneymind.agent.core;

/**
 * How much attention a finding deserves. Ordered from positive to urgent so the UI can colour
 * and sort findings consistently across all agents (Phase 20 Agent Framework).
 */
public enum Severity {
    GOOD,
    INFO,
    WARNING,
    CRITICAL
}
