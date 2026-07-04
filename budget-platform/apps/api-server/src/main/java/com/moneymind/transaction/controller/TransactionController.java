package com.moneymind.transaction.controller;

import com.moneymind.apiserver.dto.PageResponse;
import com.moneymind.auth.entity.User;
import com.moneymind.transaction.dto.TransactionRequest;
import com.moneymind.transaction.dto.TransactionResponse;
import com.moneymind.transaction.entity.TransactionType;
import com.moneymind.transaction.service.TransactionService;
import com.moneymind.transaction.service.TransactionService.TransactionFilter;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @GetMapping
    public ResponseEntity<PageResponse<TransactionResponse>> list(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) Long walletId,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        TransactionFilter filter = new TransactionFilter(walletId, categoryId, type, from, to);
        return ResponseEntity.ok(transactionService.list(user.getId(), filter, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionResponse> get(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return ResponseEntity.ok(transactionService.get(user.getId(), id));
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> create(
            @AuthenticationPrincipal User user, @Valid @RequestBody TransactionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transactionService.create(user.getId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TransactionResponse> update(
            @AuthenticationPrincipal User user, @PathVariable Long id, @Valid @RequestBody TransactionRequest request) {
        return ResponseEntity.ok(transactionService.update(user.getId(), id, request));
    }

    @PatchMapping("/{id}/reconcile")
    public ResponseEntity<TransactionResponse> reconcile(
            @AuthenticationPrincipal User user, @PathVariable Long id, @RequestParam boolean reconciled) {
        return ResponseEntity.ok(transactionService.setReconciled(user.getId(), id, reconciled));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        transactionService.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
