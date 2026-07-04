package com.moneymind.assistant.dto;

import java.util.List;

/**
 * The assistant's reply to a turn, plus the grounding metadata that produced it: whether the
 * live finance snapshot was attached and which knowledge-base excerpts were retrieved.
 */
public record AssistantChatResponse(
        Long conversationId,
        String title,
        String reply,
        String model,
        String provider,
        boolean financeGrounded,
        int knowledgeUsed,
        List<AssistantSource> sources) {
}
