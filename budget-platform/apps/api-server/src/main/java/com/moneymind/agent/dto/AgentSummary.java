package com.moneymind.agent.dto;

import com.moneymind.agent.core.Agent;

/** Lightweight description of an available agent for the "pick an agent" list. */
public record AgentSummary(String key, String displayName, String description) {

    public static AgentSummary from(Agent agent) {
        return new AgentSummary(agent.key(), agent.displayName(), agent.description());
    }
}
