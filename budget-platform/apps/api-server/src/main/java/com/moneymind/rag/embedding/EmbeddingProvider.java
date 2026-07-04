package com.moneymind.rag.embedding;

import java.util.List;

/**
 * Produces vector embeddings for text (Phase 17 RAG Foundation).
 *
 * <p>This is the seam that lets the embedding backend be swapped without touching the
 * rest of the RAG pipeline. Phase 17 ships only a local, deterministic implementation
 * (no external LLM); a hosted provider can be added later behind this same interface.
 * Implementations must return L2-normalised vectors of length {@link #dimension()} so
 * callers can treat the dot product as cosine similarity.
 */
public interface EmbeddingProvider {

    /** Identifier of the model/algorithm, stored alongside each embedding. */
    String model();

    /** Fixed length of every vector this provider returns. */
    int dimension();

    /** Embeds a single text into a normalised vector. */
    float[] embed(String text);

    /** Embeds many texts; default loops over {@link #embed(String)}. */
    default List<float[]> embedAll(List<String> texts) {
        return texts.stream().map(this::embed).toList();
    }
}
