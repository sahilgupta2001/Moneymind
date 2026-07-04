package com.moneymind.rag.repository;

import com.moneymind.rag.entity.ChunkEmbedding;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ChunkEmbeddingRepository extends JpaRepository<ChunkEmbedding, Long> {

    List<ChunkEmbedding> findByChunkIdIn(Collection<Long> chunkIds);

    @Modifying
    @Query("DELETE FROM ChunkEmbedding e WHERE e.chunkId IN :chunkIds")
    void deleteByChunkIdIn(@Param("chunkIds") Collection<Long> chunkIds);
}
