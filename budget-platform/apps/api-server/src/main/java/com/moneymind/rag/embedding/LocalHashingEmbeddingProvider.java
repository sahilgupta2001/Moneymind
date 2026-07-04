package com.moneymind.rag.embedding;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

/**
 * Deterministic, dependency-free embedding provider for the RAG foundation (Phase 17).
 *
 * <p>Uses the hashing trick (feature hashing): each token — and adjacent token bigram —
 * is hashed to a bucket in a fixed-dimension vector with a signed contribution, the
 * counts are term-frequency weighted, and the result is L2-normalised. No model file, no
 * network call, no API key: it runs anywhere and always yields the same vector for the
 * same text, which makes the rest of the pipeline verifiable end-to-end without an LLM.
 *
 * <p>It is a lexical embedding (overlapping words/phrases → higher cosine), not a learned
 * semantic one. That is intentional for a foundation layer; a hosted provider can later be
 * dropped in behind {@link EmbeddingProvider} without changing storage or search.
 */
@Component
public class LocalHashingEmbeddingProvider implements EmbeddingProvider {

    private static final String MODEL = "local-hashing-v1";

    private final int dimension;

    public LocalHashingEmbeddingProvider(@Value("${app.rag.embedding.dimension:256}") int dimension) {
        this.dimension = Math.max(16, dimension);
    }

    @Override
    public String model() {
        return MODEL;
    }

    @Override
    public int dimension() {
        return dimension;
    }

    @Override
    public float[] embed(String text) {
        float[] vec = new float[dimension];
        if (text == null || text.isBlank()) {
            return vec; // zero vector; cosine against it is 0
        }
        String[] tokens = text.toLowerCase()
                .replaceAll("[^a-z0-9\\s]", " ")
                .trim()
                .split("\\s+");

        String previous = null;
        for (String token : tokens) {
            if (token.isEmpty()) {
                continue;
            }
            addFeature(vec, token);
            if (previous != null) {
                addFeature(vec, previous + "_" + token); // bigram captures short phrases
            }
            previous = token;
        }
        normalize(vec);
        return vec;
    }

    /** Hashes a feature to a bucket and a sign, then accumulates into the vector. */
    private void addFeature(float[] vec, String feature) {
        long h = hash(feature);
        int bucket = (int) Math.floorMod(h, dimension);
        float sign = ((h >>> 33) & 1L) == 0L ? 1f : -1f; // independent sign bit
        vec[bucket] += sign;
    }

    private static long hash(String s) {
        CRC32 crc = new CRC32();
        crc.update(s.getBytes(StandardCharsets.UTF_8));
        return crc.getValue();
    }

    private static void normalize(float[] vec) {
        double sumSq = 0;
        for (float v : vec) {
            sumSq += (double) v * v;
        }
        if (sumSq == 0) {
            return;
        }
        double norm = Math.sqrt(sumSq);
        for (int i = 0; i < vec.length; i++) {
            vec[i] = (float) (vec[i] / norm);
        }
    }
}
