package com.moneymind.audit.repository;

import com.moneymind.audit.entity.AuditLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByUserIdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);
    boolean existsByEventId(String eventId);
}
