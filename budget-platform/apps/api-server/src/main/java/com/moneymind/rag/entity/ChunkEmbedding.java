package com.moneymind.rag.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * The vector embedding for a single {@link DocumentChunk} (Phase 17 RAG Foundation).
 *
 * <p>The vector is stored as a comma-separated list of floats in {@code vector}. This is
 * deliberately portable (no pgvector); similarity search loads a user's vectors and scores
 * them in-process. {@code model}/{@code dimension} record which provider produced it so a
 * future provider swap can be detected and re-embedded.
 */
@Entity
@Table(name = "chunk_embeddings")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChunkEmbedding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "chunk_id", nullable = false)
    private Long chunkId;

    @Column(name = "model", nullable = false, length = 80)
    private String model;

    @Column(name = "dimension", nullable = false)
    private int dimension;

    @Column(name = "vector", nullable = false, columnDefinition = "TEXT")
    private String vector;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        createdAt = LocalDateTime.now();
    }
}
