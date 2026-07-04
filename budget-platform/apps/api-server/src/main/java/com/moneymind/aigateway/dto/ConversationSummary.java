package com.moneymind.aigateway.dto;

import com.moneymind.aigateway.entity.AiConversation;

import java.time.LocalDateTime;

public record ConversationSummary(
        Long id,
        String title,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static ConversationSummary from(AiConversation c) {
        return new ConversationSummary(c.getId(), c.getTitle(), c.getCreatedAt(), c.getUpdatedAt());
    }
}
