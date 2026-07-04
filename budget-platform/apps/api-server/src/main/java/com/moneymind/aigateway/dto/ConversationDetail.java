package com.moneymind.aigateway.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ConversationDetail(
        Long id,
        String title,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<MessageResponse> messages) {
}
