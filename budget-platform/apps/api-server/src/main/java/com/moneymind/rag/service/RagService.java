package com.moneymind.rag.service;

import com.moneymind.rag.dto.*;
import com.moneymind.rag.embedding.EmbeddingProvider;
import com.moneymind.rag.entity.ChunkEmbedding;
import com.moneymind.rag.entity.DocumentChunk;
import com.moneymind.rag.repository.ChunkEmbeddingRepository;
import com.moneymind.rag.repository.DocumentChunkRepository;
import com.moneymind.rag.search.ScoredChunk;
import com.moneymind.rag.search.VectorCodec;
import com.moneymind.rag.search.VectorSearchProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Orchestrates the RAG foundation (Phase 17): ingest text → chunk → embed → store, and
 * retrieve the most relevant chunks for a query. This is the public entry point other
 * modules (Phase 19's assistant) build on; it owns no LLM and makes no external calls.
 *
 * <p>Ingestion is idempotent per source: re-ingesting the same {@code (sourceType, sourceId)}
 * replaces the previous chunks for it, so callers can safely re-sync a changed record.
 */
@Service
@RequiredArgsConstructor
public class RagService {

    private static final int DEFAULT_TOP_K = 5;

    private final ChunkingService chunkingService;
    private final EmbeddingProvider embeddingProvider;
    private final VectorSearchProvider vectorSearchProvider;
    private final DocumentChunkRepository chunkRepository;
    private final ChunkEmbeddingRepository embeddingRepository;

    @Transactional
    public IngestResponse ingest(Long userId, String sourceType, String sourceId, String text) {
        String type = sourceType.trim();
        String id = (sourceId == null || sourceId.isBlank()) ? null : sourceId.trim();

        // Idempotent re-ingest: drop prior chunks for this exact source first.
        if (id != null) {
            deleteSource(userId, type, id);
        }

        List<String> pieces = chunkingService.chunk(text);
        List<Long> chunkIds = new java.util.ArrayList<>(pieces.size());
        int index = 0;
        for (String piece : pieces) {
            DocumentChunk chunk = chunkRepository.save(DocumentChunk.builder()
                    .userId(userId)
                    .sourceType(type)
                    .sourceId(id)
                    .chunkIndex(index++)
                    .content(piece)
                    .tokenCount(chunkingService.estimateTokens(piece))
                    .build());

            float[] vector = embeddingProvider.embed(piece);
            embeddingRepository.save(ChunkEmbedding.builder()
                    .chunkId(chunk.getId())
                    .model(embeddingProvider.model())
                    .dimension(embeddingProvider.dimension())
                    .vector(VectorCodec.encode(vector))
                    .build());

            chunkIds.add(chunk.getId());
        }
        return new IngestResponse(chunkIds.size(), chunkIds, embeddingProvider.model(), embeddingProvider.dimension());
    }

    @Transactional(readOnly = true)
    public List<RetrievedChunkResponse> retrieve(Long userId, String query, Integer topK) {
        int k = (topK == null || topK <= 0) ? DEFAULT_TOP_K : topK;
        float[] queryVector = embeddingProvider.embed(query);
        return vectorSearchProvider.search(userId, queryVector, k).stream()
                .map(RetrievedChunkResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ChunkResponse> listChunks(Long userId) {
        return chunkRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId).stream()
                .map(ChunkResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public RagStatsResponse stats(Long userId) {
        return new RagStatsResponse(
                embeddingProvider.model(),
                embeddingProvider.dimension(),
                chunkRepository.countByUserId(userId));
    }

    @Transactional
    public void clear(Long userId) {
        List<Long> ids = chunkRepository.findByUserId(userId).stream().map(DocumentChunk::getId).toList();
        if (!ids.isEmpty()) {
            embeddingRepository.deleteByChunkIdIn(ids);
        }
        chunkRepository.deleteByUserId(userId);
    }

    @Transactional
    public void deleteSource(Long userId, String sourceType, String sourceId) {
        List<DocumentChunk> existing =
                chunkRepository.findByUserIdAndSourceTypeAndSourceId(userId, sourceType, sourceId);
        if (existing.isEmpty()) {
            return;
        }
        List<Long> ids = existing.stream().map(DocumentChunk::getId).toList();
        embeddingRepository.deleteByChunkIdIn(ids);
        chunkRepository.deleteByUserIdAndSourceTypeAndSourceId(userId, sourceType, sourceId);
    }
}
