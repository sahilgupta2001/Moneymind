package com.moneymind.rag.search;

import com.moneymind.rag.entity.ChunkEmbedding;
import com.moneymind.rag.entity.DocumentChunk;
import com.moneymind.rag.repository.ChunkEmbeddingRepository;
import com.moneymind.rag.repository.DocumentChunkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * In-process cosine-similarity search over a user's stored embeddings (Phase 17).
 *
 * <p>Loads the user's chunks and their vectors, scores each against the query, and returns
 * the top matches. This is appropriate for bounded per-user data on Spring/H2/Postgres
 * without a vector extension; for very large corpora it would be replaced by a real index
 * behind {@link VectorSearchProvider}. Vectors are L2-normalised by the embedding provider,
 * so the dot product equals cosine similarity.
 */
@Component
@RequiredArgsConstructor
public class CosineVectorSearchProvider implements VectorSearchProvider {

    private final DocumentChunkRepository chunkRepository;
    private final ChunkEmbeddingRepository embeddingRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ScoredChunk> search(Long userId, float[] queryVector, int topK) {
        if (topK <= 0 || queryVector == null || queryVector.length == 0) {
            return List.of();
        }
        List<DocumentChunk> chunks = chunkRepository.findByUserId(userId);
        if (chunks.isEmpty()) {
            return List.of();
        }
        Map<Long, DocumentChunk> byId = new HashMap<>();
        for (DocumentChunk c : chunks) {
            byId.put(c.getId(), c);
        }

        List<ChunkEmbedding> embeddings = embeddingRepository.findByChunkIdIn(byId.keySet());
        List<ScoredChunk> scored = new ArrayList<>(embeddings.size());
        for (ChunkEmbedding e : embeddings) {
            DocumentChunk chunk = byId.get(e.getChunkId());
            if (chunk == null) {
                continue; // defensive: embedding for a chunk not owned by this user
            }
            float[] vec = VectorCodec.decode(e.getVector());
            double score = dot(queryVector, vec);
            scored.add(new ScoredChunk(chunk, score));
        }

        scored.sort(Comparator.comparingDouble(ScoredChunk::score).reversed());
        return scored.size() > topK ? new ArrayList<>(scored.subList(0, topK)) : scored;
    }

    private static double dot(float[] a, float[] b) {
        int n = Math.min(a.length, b.length);
        double sum = 0;
        for (int i = 0; i < n; i++) {
            sum += (double) a[i] * b[i];
        }
        return sum;
    }
}
