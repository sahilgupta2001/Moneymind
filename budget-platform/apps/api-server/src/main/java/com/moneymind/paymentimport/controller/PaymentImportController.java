package com.moneymind.paymentimport.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.paymentimport.dto.ApiKeyResponse;
import com.moneymind.paymentimport.dto.ConfirmImportRequest;
import com.moneymind.paymentimport.dto.ParseMessageRequest;
import com.moneymind.paymentimport.dto.PendingImportResponse;
import com.moneymind.paymentimport.entity.ImportSource;
import com.moneymind.paymentimport.service.PaymentImportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Smart Import: paste-to-parse, review inbox, confirm/reject, and webhook key management (JWT). */
@RestController
@RequestMapping("/imports")
@RequiredArgsConstructor
public class PaymentImportController {

    private final PaymentImportService importService;

    @PostMapping("/parse")
    public ResponseEntity<PendingImportResponse> parse(
            @AuthenticationPrincipal User user, @Valid @RequestBody ParseMessageRequest request) {
        return ResponseEntity.ok(importService.parseAndStage(user.getId(), request.rawText(), ImportSource.PASTE));
    }

    @GetMapping
    public ResponseEntity<List<PendingImportResponse>> listPending(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(importService.listPending(user.getId()));
    }

    @GetMapping("/pending-count")
    public ResponseEntity<Map<String, Long>> pendingCount(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(Map.of("count", importService.pendingCount(user.getId())));
    }

    @PostMapping("/{id}/confirm")
    public ResponseEntity<Void> confirm(
            @AuthenticationPrincipal User user, @PathVariable Long id,
            @Valid @RequestBody ConfirmImportRequest request) {
        importService.confirm(user.getId(), id, request.walletId(), request.categoryId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> reject(@AuthenticationPrincipal User user, @PathVariable Long id) {
        importService.reject(user.getId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api-key")
    public ResponseEntity<ApiKeyResponse> generateApiKey(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(importService.generateApiKey(user.getId()));
    }
}
