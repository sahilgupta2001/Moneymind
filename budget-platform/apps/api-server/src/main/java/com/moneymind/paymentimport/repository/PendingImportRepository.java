package com.moneymind.paymentimport.repository;

import com.moneymind.paymentimport.entity.ImportStatus;
import com.moneymind.paymentimport.entity.PendingImport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PendingImportRepository extends JpaRepository<PendingImport, Long> {
    List<PendingImport> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, ImportStatus status);
    Optional<PendingImport> findByIdAndUserId(Long id, Long userId);
    boolean existsByUserIdAndDedupeKey(Long userId, String dedupeKey);
    long countByUserIdAndStatus(Long userId, ImportStatus status);
}
