package com.moneymind.auth.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.auth.dto.AuthResponse;
import com.moneymind.auth.dto.LoginRequest;
import com.moneymind.auth.entity.User;
import com.moneymind.auth.entity.UserBackupCode;
import com.moneymind.auth.repository.UserBackupCodeRepository;
import com.moneymind.auth.repository.UserRepository;
import com.moneymind.auth.security.JwtTokenProvider;
import com.moneymind.auth.security.TotpService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Focuses on the 2FA branches of login: the "code required" signal, backup-code redemption
 * (including dash normalization and single-use consumption), and brute-force accounting.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String EMAIL = "priya@moneymind.local";

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtTokenProvider tokenProvider;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private LoginAttemptService loginAttemptService;
    @Mock private TotpService totpService;
    @Mock private UserBackupCodeRepository backupCodeRepository;

    @InjectMocks private AuthService service;

    private User enabledUser() {
        return User.builder()
                .id(1L).email(EMAIL).passwordHash("hash").totpEnabled(true)
                .totpSecret("SECRET").tokenVersion(0).build();
    }

    @Test
    void promptsForCodeWhenTwoFactorEnabledAndNoCodeGiven() {
        when(loginAttemptService.isBlocked(EMAIL)).thenReturn(false);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(enabledUser()));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.login(new LoginRequest(EMAIL, "pw", null)));

        assertEquals("Two-factor authentication code required", ex.getMessage());
        // A correct password missing only the second factor must NOT count as a failed attempt.
        verify(loginAttemptService, never()).recordFailure(EMAIL);
        verify(loginAttemptService, never()).recordSuccess(EMAIL);
    }

    @Test
    void acceptsAndConsumesABackupCodeWhenTotpFails() {
        User user = enabledUser();
        when(loginAttemptService.isBlocked(EMAIL)).thenReturn(false);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(totpService.verifyCode("SECRET", "ABCDE-12345")).thenReturn(false);
        UserBackupCode code = UserBackupCode.builder().id(5L).userId(1L).codeHash("HASH").used(false).build();
        when(backupCodeRepository.findByUserIdAndUsedFalse(1L)).thenReturn(List.of(code));
        // The dash is stripped and the value upper-cased before matching the stored hash.
        when(passwordEncoder.matches("ABCDE12345", "HASH")).thenReturn(true);
        when(tokenProvider.generateAccessToken(EMAIL, 0)).thenReturn("access");
        when(tokenProvider.generateRefreshToken(EMAIL, 0)).thenReturn("refresh");

        AuthResponse res = service.login(new LoginRequest(EMAIL, "pw", "ABCDE-12345"));

        assertEquals("access", res.accessToken());
        assertTrue(code.isUsed(), "redeemed backup code must be marked used");
        verify(backupCodeRepository).save(code);
        verify(loginAttemptService).recordSuccess(EMAIL);
    }

    @Test
    void rejectsAndCountsAnInvalidTwoFactorCode() {
        when(loginAttemptService.isBlocked(EMAIL)).thenReturn(false);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(enabledUser()));
        when(totpService.verifyCode(anyString(), anyString())).thenReturn(false);
        when(backupCodeRepository.findByUserIdAndUsedFalse(1L)).thenReturn(List.of()); // no backup match

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.login(new LoginRequest(EMAIL, "pw", "000000")));

        assertEquals("Invalid two-factor code", ex.getMessage());
        verify(loginAttemptService).recordFailure(EMAIL); // wrong code IS a failed attempt
        verify(loginAttemptService, never()).recordSuccess(EMAIL);
    }
}
