package com.moneymind.auth.controller;

import com.moneymind.auth.dto.AuthResponse;
import com.moneymind.auth.dto.ForgotPasswordRequest;
import com.moneymind.auth.dto.ForgotPasswordResponse;
import com.moneymind.auth.dto.GoogleAuthRequest;
import com.moneymind.auth.dto.LoginRequest;
import com.moneymind.auth.dto.RefreshTokenRequest;
import com.moneymind.auth.dto.RegisterRequest;
import com.moneymind.auth.dto.ResetPasswordRequest;
import com.moneymind.auth.dto.TwoFactorBackupCodesResponse;
import com.moneymind.auth.dto.TwoFactorSetupResponse;
import com.moneymind.auth.dto.TwoFactorStatusResponse;
import com.moneymind.auth.dto.TwoFactorVerifyRequest;
import com.moneymind.auth.entity.User;
import com.moneymind.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/google")
    public ResponseEntity<AuthResponse> googleAuth(@Valid @RequestBody GoogleAuthRequest request) {
        return ResponseEntity.ok(authService.googleAuth(request.credential()));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ForgotPasswordResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return ResponseEntity.ok(authService.requestPasswordReset(request.email()));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request.token(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refresh(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal User user) {
        authService.logout(user.getEmail());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponse.UserInfo> me(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(
                new AuthResponse.UserInfo(user.getId(), user.getEmail(), user.getName(), user.getRole(), user.getBaseCurrency()));
    }

    @GetMapping("/2fa/status")
    public ResponseEntity<TwoFactorStatusResponse> twoFactorStatus(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(authService.twoFactorStatus(user.getEmail()));
    }

    @PostMapping("/2fa/setup")
    public ResponseEntity<TwoFactorSetupResponse> setupTwoFactor(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(authService.setupTwoFactor(user.getEmail()));
    }

    @PostMapping("/2fa/enable")
    public ResponseEntity<TwoFactorBackupCodesResponse> enableTwoFactor(
            @AuthenticationPrincipal User user, @Valid @RequestBody TwoFactorVerifyRequest request) {
        return ResponseEntity.ok(authService.enableTwoFactor(user.getEmail(), request.code()));
    }

    @PostMapping("/2fa/backup-codes")
    public ResponseEntity<TwoFactorBackupCodesResponse> regenerateBackupCodes(
            @AuthenticationPrincipal User user, @Valid @RequestBody TwoFactorVerifyRequest request) {
        return ResponseEntity.ok(authService.regenerateBackupCodes(user.getEmail(), request.code()));
    }

    @PostMapping("/2fa/disable")
    public ResponseEntity<Void> disableTwoFactor(
            @AuthenticationPrincipal User user, @Valid @RequestBody TwoFactorVerifyRequest request) {
        authService.disableTwoFactor(user.getEmail(), request.code());
        return ResponseEntity.noContent().build();
    }
}
