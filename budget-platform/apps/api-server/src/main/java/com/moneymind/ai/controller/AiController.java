package com.moneymind.ai.controller;

import com.moneymind.ai.dto.AiAnswerResponse;
import com.moneymind.ai.dto.AiQueryRequest;
import com.moneymind.ai.dto.InsightsResponse;
import com.moneymind.ai.service.AiService;
import com.moneymind.apiserver.ratelimit.AiRateLimitService;
import com.moneymind.auth.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;
    private final AiRateLimitService aiRateLimit;

    /** Lets the frontend show/hide the feature and warn when the API key isn't set. */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Boolean>> status() {
        return ResponseEntity.ok(Map.of("configured", aiService.isConfigured()));
    }

    @PostMapping("/ask")
    public ResponseEntity<AiAnswerResponse> ask(
            @AuthenticationPrincipal User user, @Valid @RequestBody AiQueryRequest request) {
        aiRateLimit.check(user.getId());
        return ResponseEntity.ok(aiService.ask(user.getId(), request.question()));
    }

    @GetMapping("/insights")
    public ResponseEntity<InsightsResponse> insights(@AuthenticationPrincipal User user) {
        aiRateLimit.check(user.getId());
        return ResponseEntity.ok(aiService.insights(user.getId()));
    }
}
