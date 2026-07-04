package com.moneymind.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * A turn sent to the Financial Assistant (Phase 19). A null {@code conversationId} starts a
 * new grounded conversation; otherwise the message continues an existing one.
 */
public record AssistantChatRequest(
        Long conversationId,
        @NotBlank @Size(max = 4000) String message) {
}
