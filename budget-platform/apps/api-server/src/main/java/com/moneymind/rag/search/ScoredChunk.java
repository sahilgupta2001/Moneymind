package com.moneymind.rag.search;

import com.moneymind.rag.entity.DocumentChunk;

/** A retrieved chunk paired with its similarity score (higher = more relevant). */
public record ScoredChunk(DocumentChunk chunk, double score) {
}
