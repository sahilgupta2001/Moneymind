package com.moneymind.assistant.controller;

import com.moneymind.aigateway.dto.ConversationDetail;
import com.moneymind.aigateway.dto.ConversationSummary;
import com.moneymind.aigateway.dto.MessageResponse;
import com.moneymind.aigateway.entity.AiConversation;
import com.moneymind.aigateway.service.ConversationManager;
import com.moneymind.assistant.dto.AssistantChatRequest;
import com.moneymind.assistant.dto.AssistantChatResponse;
import com.moneymind.assistant.dto.AssistantStatusResponse;
import com.moneymind.assistant.service.AssistantService;
import com.moneymind.apiserver.ratelimit.AiRateLimitService;
import com.moneymind.auth.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Financial Assistant API (Phase 19): grounded conversational AI over the user's own finances
 * plus their knowledge base. Sending goes through {@link AssistantService} (finance + RAG
 * grounding); conversation listing/detail/deletion reuse the Phase 18 {@link ConversationManager}
 * since the assistant's turns are stored in the same conversation store as the raw gateway.
 *
 * <p>Works out of the box via the local echo provider; setting {@code ANTHROPIC_API_KEY}
 * upgrades replies to Claude transparently.
 */
@RestController
@RequestMapping("/assistant")
@RequiredArgsConstructor
public class AssistantController {

    private final AssistantService assistantService;
    private final ConversationManager conversationManager;
    private final AiRateLimitService aiRateLimit;

    @GetMapping("/status")
    public ResponseEntity<AssistantStatusResponse> status(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(assistantService.status(user.getId()));
    }

    @PostMapping("/chat")
    public ResponseEntity<AssistantChatResponse> chat(
            @AuthenticationPrincipal User user, @Valid @RequestBody AssistantChatRequest request) {
        aiRateLimit.check(user.getId());
        return ResponseEntity.ok(
                assistantService.chat(user.getId(), request.conversationId(), request.message()));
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
