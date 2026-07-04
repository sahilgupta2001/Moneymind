package com.moneymind.rag.dto;

import com.moneymind.rag.search.ScoredChunk;

public record RetrievedChunkResponse(
        Long chunkId,
        String sourceType,
        String sourceId,
        int chunkIndex,
        String content,
        double score) {

    public static RetrievedChunkResponse from(ScoredChunk scored) {
        var c = scored.chunk();
        return new RetrievedChunkResponse(
                c.getId(), c.getSourceType(), c.getSourceId(), c.getChunkIndex(), c.getContent(), scored.score());
    }
}
