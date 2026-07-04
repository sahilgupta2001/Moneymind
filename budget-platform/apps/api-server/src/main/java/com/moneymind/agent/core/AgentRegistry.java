package com.moneymind.agent.core;

import com.moneymind.apiserver.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Discovers and indexes every {@link Agent} bean (Phase 20). Spring injects all implementations,
 * so the set of agents is whatever is on the classpath — no central registration list to keep in
 * sync. Lookups are by {@link Agent#key()}; an unknown key is a 404.
 */
@Component
public class AgentRegistry {

    private final Map<String, Agent> agents = new LinkedHashMap<>();

    public AgentRegistry(List<Agent> discovered) {
        for (Agent agent : discovered) {
            agents.put(agent.key(), agent);
        }
    }

    public List<Agent> all() {
        return List.copyOf(agents.values());
    }

    public Agent require(String key) {
        Agent agent = agents.get(key);
        if (agent == null) {
            throw new BusinessException("Unknown agent: " + key, HttpStatus.NOT_FOUND);
        }
        return agent;
    }
}
