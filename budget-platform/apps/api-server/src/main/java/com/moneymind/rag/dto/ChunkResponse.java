package com.moneymind.rag.dto;

import com.moneymind.rag.entity.DocumentChunk;

import java.time.LocalDateTime;

public record ChunkResponse(
        Long id,
        String sourceType,
        String sourceId,
        int chunkIndex,
        String content,
        int tokenCount,
        LocalDateTime createdAt) {

    public static ChunkResponse from(DocumentChunk c) {
        return new ChunkResponse(
                c.getId(), c.getSourceType(), c.getSourceId(), c.getChunkIndex(),
                c.getContent(), c.getTokenCount(), c.getCreatedAt());
    }
}
