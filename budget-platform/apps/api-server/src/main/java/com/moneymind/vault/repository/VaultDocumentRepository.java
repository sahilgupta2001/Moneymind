package com.moneymind.vault.repository;

import com.moneymind.vault.entity.VaultDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VaultDocumentRepository extends JpaRepository<VaultDocument, Long> {
    List<VaultDocument> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<VaultDocument> findByIdAndUserId(Long id, Long userId);
    long countByUserId(Long userId);
}
