package com.moneymind.rag.search;

import java.util.List;

/**
 * Finds the chunks whose embeddings are most similar to a query vector, scoped to one
 * user (Phase 17 RAG Foundation).
 *
 * <p>The seam that hides where/how vectors are searched. Phase 17 ships an in-process
 * cosine implementation over the user's stored vectors; a real vector index (pgvector,
 * a dedicated store) can replace it later behind this interface.
 */
public interface VectorSearchProvider {

    /**
     * Returns up to {@code topK} of the user's chunks ranked by descending similarity to
     * {@code queryVector}. Never returns chunks belonging to another user.
     */
    List<ScoredChunk> search(Long userId, float[] queryVector, int topK);
}
