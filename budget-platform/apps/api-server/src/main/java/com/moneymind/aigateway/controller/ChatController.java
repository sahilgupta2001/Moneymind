package com.moneymind.aigateway.controller;

import com.moneymind.aigateway.dto.*;
import com.moneymind.aigateway.entity.AiConversation;
import com.moneymind.aigateway.llm.LlmProvider;
import com.moneymind.aigateway.service.AiGateway;
import com.moneymind.aigateway.service.ConversationManager;
import com.moneymind.apiserver.ratelimit.AiRateLimitService;
import com.moneymind.auth.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Conversational AI API on top of the gateway (Phase 18). Without an API key it is served
 * by the local echo provider, so every endpoint works out of the box; setting
 * {@code ANTHROPIC_API_KEY} upgrades replies to Claude transparently.
 */
@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {

    private final AiGateway aiGateway;
    private final ConversationManager conversationManager;
    private final AiRateLimitService aiRateLimit;

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status() {
        LlmProvider provider = aiGateway.activeProvider();
        return ResponseEntity.ok(Map.of(
                "provider", provider.name(),
                "model", provider.model(),
                "live", "anthropic".equals(provider.name())));
    }

    @PostMapping
    public ResponseEntity<ChatResponse> chat(
            @AuthenticationPrincipal User user, @Valid @RequestBody ChatRequest request) {
        aiRateLimit.check(user.getId());
        return ResponseEntity.ok(ChatResponse.from(
                aiGateway.chat(user.getId(), request.conversationId(), request.message())));
    }

    @GetMapping("/conversations")
    public ResponseEntity<List<ConversationSummary>> conversations(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(conversationManager.list(user.getId()).stream()
                .map(ConversationSummary::from)
                .toList());
    }

    @GetMapping("/conversations/{id}")
    public ResponseEntity<ConversationDetail> conversation(
            @AuthenticationPrincipal User user, @PathVariable Long id) {
        AiConversation c = conversationManager.require(user.getId(), id);
        List<MessageResponse> messages = conversationManager.history(c.getId()).stream()
                .map(MessageResponse::from)
                .toList();
        return ResponseEntity.ok(new ConversationDetail(
                c.getId(), c.getTitle(), c.getCreatedAt(), c.getUpdatedAt(), messages));
    }

    @DeleteMapping("/conversations/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        conversationManager.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
