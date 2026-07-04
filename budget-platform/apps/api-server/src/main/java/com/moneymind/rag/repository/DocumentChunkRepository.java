package com.moneymind.rag.repository;

import com.moneymind.rag.entity.DocumentChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, Long> {

    List<DocumentChunk> findByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    List<DocumentChunk> findByUserIdAndSourceTypeAndSourceId(Long userId, String sourceType, String sourceId);

    long countByUserId(Long userId);

    List<DocumentChunk> findByUserId(Long userId);

    @Modifying
    @Query("DELETE FROM DocumentChunk c WHERE c.userId = :userId")
    void deleteByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("DELETE FROM DocumentChunk c WHERE c.userId = :userId AND c.sourceType = :sourceType AND c.sourceId = :sourceId")
    void deleteByUserIdAndSourceTypeAndSourceId(@Param("userId") Long userId,
                                                @Param("sourceType") String sourceType,
                                                @Param("sourceId") String sourceId);
}
