package com.moneymind.aigateway.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Send a message to the assistant. A null {@code conversationId} starts a new conversation. */
public record ChatRequest(
        Long conversationId,
        @NotBlank @Size(max = 4000) String message) {
}
