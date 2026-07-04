package com.moneymind.audit.controller;

import com.moneymind.audit.dto.AuditLogResponse;
import com.moneymind.audit.repository.AuditLogRepository;
import com.moneymind.auth.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Read-only access to the append-only audit trail (no edit/delete endpoints by design). */
@RestController
@RequestMapping("/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditLogRepository repository;

    @GetMapping
    public ResponseEntity<List<AuditLogResponse>> list(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false, defaultValue = "100") int limit) {
        int capped = Math.min(Math.max(limit, 1), 500);
        List<AuditLogResponse> rows = repository
                .findByUserIdOrderByCreatedAtDescIdDesc(user.getId(), PageRequest.of(0, capped))
                .stream().map(AuditLogResponse::from).toList();
        return ResponseEntity.ok(rows);
    }
}
