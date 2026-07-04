package com.moneymind.wallet.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.wallet.dto.WalletRequest;
import com.moneymind.wallet.dto.WalletResponse;
import com.moneymind.wallet.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/wallets")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @GetMapping
    public ResponseEntity<List<WalletResponse>> list(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(walletService.list(user.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<WalletResponse> get(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return ResponseEntity.ok(walletService.get(user.getId(), id));
    }

    @PostMapping
    public ResponseEntity<WalletResponse> create(
            @AuthenticationPrincipal User user, @Valid @RequestBody WalletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(walletService.create(user.getId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<WalletResponse> update(
            @AuthenticationPrincipal User user, @PathVariable Long id, @Valid @RequestBody WalletRequest request) {
        return ResponseEntity.ok(walletService.update(user.getId(), id, request));
    }

    @PatchMapping("/{id}/archive")
    public ResponseEntity<WalletResponse> archive(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return ResponseEntity.ok(walletService.setArchived(user.getId(), id, true));
    }

    @PatchMapping("/{id}/unarchive")
    public ResponseEntity<WalletResponse> unarchive(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return ResponseEntity.ok(walletService.setArchived(user.getId(), id, false));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        walletService.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
