package com.moneymind.agent.core;

/**
 * What an agent is given to do its job. Currently just the owning user — each agent pulls the
 * specific data it needs from the domain services it depends on. Kept as a type (rather than a
 * bare userId) so the framework can enrich context later without changing every agent signature.
 */
public record AgentContext(Long userId) {
}
