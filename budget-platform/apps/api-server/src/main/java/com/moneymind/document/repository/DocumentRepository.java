package com.moneymind.document.repository;

import com.moneymind.document.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findByUserIdAndTransactionIdOrderByCreatedAtAsc(Long userId, Long transactionId);

    Optional<Document> findByIdAndUserId(Long id, Long userId);

    long countByUserIdAndTransactionId(Long userId, Long transactionId);
}
