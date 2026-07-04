package com.moneymind.assistant.dto;

import com.moneymind.rag.dto.RetrievedChunkResponse;

/**
 * A knowledge-base excerpt the assistant was grounded on for a given answer, surfaced to the
 * UI for transparency ("here's what I read"). Maps from a Phase 17 retrieval result.
 */
public record AssistantSource(
        Long chunkId,
        String sourceType,
        String sourceId,
        int chunkIndex,
        double score,
        String snippet) {

    private static final int SNIPPET_MAX = 200;

    public static AssistantSource from(RetrievedChunkResponse r) {
        String content = r.content() == null ? "" : r.content().strip();
        String snippet = content.length() <= SNIPPET_MAX
                ? content
                : content.substring(0, SNIPPET_MAX) + "…";
        return new AssistantSource(
                r.chunkId(), r.sourceType(), r.sourceId(), r.chunkIndex(), r.score(), snippet);
    }
}
