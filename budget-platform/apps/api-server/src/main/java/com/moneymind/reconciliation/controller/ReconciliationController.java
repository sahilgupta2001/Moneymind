package com.moneymind.reconciliation.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.reconciliation.dto.ReconciliationResponse;
import com.moneymind.reconciliation.service.ReconciliationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/reconciliation")
@RequiredArgsConstructor
public class ReconciliationController {

    private final ReconciliationService reconciliationService;

    @GetMapping("/{walletId}")
    public ResponseEntity<ReconciliationResponse> forWallet(
            @AuthenticationPrincipal User user, @PathVariable Long walletId) {
        return ResponseEntity.ok(reconciliationService.forWallet(user.getId(), walletId));
    }
}
