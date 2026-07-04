package com.moneymind.aigateway.dto;

import com.moneymind.aigateway.service.AiGateway.ChatResult;

public record ChatResponse(
        Long conversationId,
        String title,
        String reply,
        String model,
        String provider) {

    public static ChatResponse from(ChatResult r) {
        return new ChatResponse(r.conversationId(), r.title(), r.reply(), r.model(), r.provider());
    }
}
