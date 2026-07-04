package com.moneymind.loan.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.loan.dto.LoanRequest;
import com.moneymind.loan.dto.LoanResponse;
import com.moneymind.loan.dto.RepaymentRequest;
import com.moneymind.loan.service.LoanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/loans")
@RequiredArgsConstructor
public class LoanController {

    private final LoanService loanService;

    @GetMapping
    public ResponseEntity<List<LoanResponse>> list(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(loanService.list(user.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LoanResponse> get(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return ResponseEntity.ok(loanService.get(user.getId(), id));
    }

    @PostMapping
    public ResponseEntity<LoanResponse> create(
            @AuthenticationPrincipal User user, @Valid @RequestBody LoanRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(loanService.create(user.getId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LoanResponse> update(
            @AuthenticationPrincipal User user, @PathVariable Long id, @Valid @RequestBody LoanRequest request) {
        return ResponseEntity.ok(loanService.update(user.getId(), id, request));
    }

    @PatchMapping("/{id}/repay")
    public ResponseEntity<LoanResponse> repay(
            @AuthenticationPrincipal User user, @PathVariable Long id, @Valid @RequestBody RepaymentRequest request) {
        return ResponseEntity.ok(loanService.recordRepayment(user.getId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        loanService.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
