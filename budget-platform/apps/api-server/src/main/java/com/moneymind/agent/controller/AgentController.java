package com.moneymind.agent.controller;

import com.moneymind.agent.core.AgentExecutionFramework;
import com.moneymind.agent.core.AgentExecutionFramework.AdvisorResult;
import com.moneymind.agent.core.AgentRegistry;
import com.moneymind.agent.core.AgentReport;
import com.moneymind.agent.dto.AgentSummary;
import com.moneymind.apiserver.ratelimit.AiRateLimitService;
import com.moneymind.auth.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Agent Framework API (Phase 20): list the specialised agents, run one or all of them for the
 * current user, and get a synthesised advisor action plan. Analysis is deterministic; the advice
 * narrative goes through the AI gateway and works out of the box via the local echo provider.
 */
@RestController
@RequestMapping("/agents")
@RequiredArgsConstructor
public class AgentController {

    private final AgentRegistry registry;
    private final AgentExecutionFramework framework;
    private final AiRateLimitService aiRateLimit;

    @GetMapping
    public ResponseEntity<List<AgentSummary>> list() {
        return ResponseEntity.ok(registry.all().stream().map(AgentSummary::from).toList());
    }

    @GetMapping("/reports")
    public ResponseEntity<List<AgentReport>> reports(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(framework.runAll(user.getId()));
    }

    @GetMapping("/advice")
    public ResponseEntity<AdvisorResult> advice(@AuthenticationPrincipal User user) {
        aiRateLimit.check(user.getId());
        return ResponseEntity.ok(framework.advise(user.getId()));
    }

    @GetMapping("/{key}")
    public ResponseEntity<AgentReport> run(
            @AuthenticationPrincipal User user, @PathVariable String key) {
        return ResponseEntity.ok(framework.run(user.getId(), key));
    }
}
