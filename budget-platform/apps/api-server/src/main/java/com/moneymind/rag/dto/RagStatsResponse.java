package com.moneymind.rag.dto;

public record RagStatsResponse(
        String embeddingModel,
        int dimension,
        long chunkCount) {
}
