package com.moneymind.recurring.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.recurring.dto.RecurringTransactionRequest;
import com.moneymind.recurring.dto.RecurringTransactionResponse;
import com.moneymind.recurring.service.RecurringTransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/recurring")
@RequiredArgsConstructor
public class RecurringTransactionController {

    private final RecurringTransactionService recurringService;

    @GetMapping
    public ResponseEntity<List<RecurringTransactionResponse>> list(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(recurringService.list(user.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RecurringTransactionResponse> get(
            @AuthenticationPrincipal User user, @PathVariable Long id) {
        return ResponseEntity.ok(recurringService.get(user.getId(), id));
    }

    @PostMapping
    public ResponseEntity<RecurringTransactionResponse> create(
            @AuthenticationPrincipal User user, @Valid @RequestBody RecurringTransactionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(recurringService.create(user.getId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RecurringTransactionResponse> update(
            @AuthenticationPrincipal User user, @PathVariable Long id,
            @Valid @RequestBody RecurringTransactionRequest request) {
        return ResponseEntity.ok(recurringService.update(user.getId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        recurringService.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }

    /** Manually generate any of the user's due transactions now (also runs nightly via scheduler). */
    @PostMapping("/run")
    public ResponseEntity<Map<String, Integer>> run(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(Map.of("generated", recurringService.processDue(user.getId())));
    }
}
