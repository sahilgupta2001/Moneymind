package com.moneymind.aigateway.service;

import com.moneymind.aigateway.entity.AiConversation;
import com.moneymind.aigateway.entity.AiMessage;
import com.moneymind.aigateway.llm.AnthropicLlmProvider;
import com.moneymind.aigateway.llm.EchoLlmProvider;
import com.moneymind.aigateway.llm.LlmMessage;
import com.moneymind.aigateway.llm.LlmProvider;
import com.moneymind.aigateway.llm.LlmRequest;
import com.moneymind.aigateway.llm.LlmResponse;
import com.moneymind.aigateway.prompt.PromptManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * The AI Gateway (Phase 18): the single entry point for conversational AI in MoneyMind.
 *
 * <p>It wires together the pieces so callers don't have to: pick the active {@link
 * LlmProvider} (real Anthropic when a key is set, else the local echo fallback), assemble
 * the system prompt via {@link PromptManager}, replay conversation history as memory, call
 * the provider, and persist both turns via {@link ConversationManager}.
 *
 * <p>{@link #chat(Long, Long, String, List)} accepts grounding-context blocks so Phase 19
 * can inject finance snapshots and retrieved RAG chunks without changing this layer.
 */
@Service
public class AiGateway {

    private final AnthropicLlmProvider anthropicProvider;
    private final EchoLlmProvider echoProvider;
    private final PromptManager promptManager;
    private final ConversationManager conversationManager;
    private final int historyLimit;

    public AiGateway(
            AnthropicLlmProvider anthropicProvider,
            EchoLlmProvider echoProvider,
            PromptManager promptManager,
            ConversationManager conversationManager,
            @Value("${app.ai.history-limit:20}") int historyLimit) {
        this.anthropicProvider = anthropicProvider;
        this.echoProvider = echoProvider;
        this.promptManager = promptManager;
        this.conversationManager = conversationManager;
        this.historyLimit = Math.max(2, historyLimit);
    }

    /** The provider that will actually serve requests right now. */
    public LlmProvider activeProvider() {
        return anthropicProvider.isConfigured() ? anthropicProvider : echoProvider;
    }

    /**
     * One-shot, stateless generation: no conversation is created or persisted. Used by callers
     * (e.g. the Phase 20 agent advisor) that want a single grounded completion rather than a
     * remembered chat. The system prompt is assembled from the given grounding context blocks.
     */
    public LlmResponse generate(List<String> contextBlocks, String userMessage) {
        return activeProvider().generate(new LlmRequest(
                promptManager.systemPrompt(contextBlocks), List.of(LlmMessage.user(userMessage))));
    }

    public ChatResult chat(Long userId, Long conversationId, String message) {
        return chat(userId, conversationId, message, List.of());
    }

    @Transactional
    public ChatResult chat(Long userId, Long conversationId, String message, List<String> contextBlocks) {
        AiConversation conversation = (conversationId == null)
                ? conversationManager.create(userId, promptManager.deriveTitle(message))
                : conversationManager.require(userId, conversationId);

        // Persist the user turn first so history is consistent even if generation fails.
        conversationManager.append(conversation.getId(), AiMessage.Role.USER, message, null);

        List<LlmMessage> turns = toLlmMessages(conversationManager.history(conversation.getId()));
        LlmProvider provider = activeProvider();
        LlmResponse response = provider.generate(
                new LlmRequest(promptManager.systemPrompt(contextBlocks), turns));

        conversationManager.append(
                conversation.getId(), AiMessage.Role.ASSISTANT, response.content(), response.model());

        return new ChatResult(conversation.getId(), conversation.getTitle(),
                response.content(), response.model(), provider.name());
    }

    /** Maps stored messages to provider turns, keeping only the most recent window. */
    private List<LlmMessage> toLlmMessages(List<AiMessage> stored) {
        List<LlmMessage> turns = new ArrayList<>();
        for (AiMessage m : stored) {
            if (m.getRole() == AiMessage.Role.USER) {
                turns.add(LlmMessage.user(m.getContent()));
            } else if (m.getRole() == AiMessage.Role.ASSISTANT) {
                turns.add(LlmMessage.assistant(m.getContent()));
            }
        }
        if (turns.size() > historyLimit) {
            turns = new ArrayList<>(turns.subList(turns.size() - historyLimit, turns.size()));
        }
        return turns;
    }

    /** Result of a chat turn returned to the controller. */
    public record ChatResult(
            Long conversationId, String title, String reply, String model, String provider) {
    }
}
