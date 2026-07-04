package com.moneymind.aigateway.dto;

import com.moneymind.aigateway.entity.AiMessage;

import java.time.LocalDateTime;

public record MessageResponse(
        Long id,
        String role,
        String content,
        String model,
        LocalDateTime createdAt) {

    public static MessageResponse from(AiMessage m) {
        return new MessageResponse(
                m.getId(), m.getRole().name(), m.getContent(), m.getModel(), m.getCreatedAt());
    }
}
