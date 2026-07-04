package com.moneymind.assistant.dto;

/**
 * Capability snapshot for the Financial Assistant: which LLM provider is active, whether it's
 * the real (live) one, and how much grounding is available (finance snapshot is always on;
 * knowledge-base grounding depends on how many chunks the user has ingested).
 */
public record AssistantStatusResponse(
        String provider,
        String model,
        boolean live,
        boolean financeGrounding,
        long knowledgeChunks) {
}
