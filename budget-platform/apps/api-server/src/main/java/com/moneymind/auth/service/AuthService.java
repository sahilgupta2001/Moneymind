package com.moneymind.auth.service;

import com.moneymind.auth.dto.AuthResponse;
import com.moneymind.auth.dto.ForgotPasswordResponse;
import com.moneymind.auth.dto.GoogleTokenInfo;
import com.moneymind.auth.dto.LoginRequest;
import com.moneymind.auth.dto.RefreshTokenRequest;
import com.moneymind.auth.dto.RegisterRequest;
import com.moneymind.auth.dto.TwoFactorBackupCodesResponse;
import com.moneymind.auth.dto.TwoFactorSetupResponse;
import com.moneymind.auth.dto.TwoFactorStatusResponse;
import com.moneymind.auth.entity.User;
import com.moneymind.auth.entity.UserBackupCode;
import com.moneymind.auth.repository.UserBackupCodeRepository;
import com.moneymind.auth.repository.UserRepository;
import com.moneymind.auth.security.JwtTokenProvider;
import com.moneymind.auth.security.TotpService;
import com.moneymind.apiserver.exception.BusinessException;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final AuthenticationManager authenticationManager;
    private final LoginAttemptService loginAttemptService;
    private final TotpService totpService;
    private final UserBackupCodeRepository backupCodeRepository;

    @Value("${app.google.client-id:}")
    private String googleClientId;

    /** Dev-only: when true, the forgot-password response carries the raw token so the flow is
     *  testable without an email service. Must stay false in production (token is emailed instead). */
    @Value("${app.password-reset.expose-token:false}")
    private boolean exposeResetToken;

    @Value("${app.password-reset.expiry-minutes:30}")
    private long resetExpiryMinutes;

    private final RestTemplate restTemplate = new RestTemplate();

    private static final int BACKUP_CODE_COUNT = 10;
    private static final int BACKUP_CODE_LEN = 10;
    // No 0/O/1/I so handwritten codes aren't ambiguous.
    private static final String BACKUP_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessException("Email already registered", HttpStatus.CONFLICT);
        }
        User user = User.builder()
                .name(request.name())
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .build();
        userRepository.save(user);
        return buildAuthResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        if (loginAttemptService.isBlocked(request.email())) {
            throw new BusinessException(
                    "Too many failed login attempts. Please try again later.",
                    HttpStatus.TOO_MANY_REQUESTS);
        }
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        } catch (AuthenticationException ex) {
            loginAttemptService.recordFailure(request.email());
            throw ex;
        }
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BusinessException("User not found", HttpStatus.NOT_FOUND));
        if (user.isTotpEnabled()) {
            if (request.totpCode() == null || request.totpCode().isBlank()) {
                // Password was correct but the second factor is missing. Signal the client to
                // prompt for a code; do NOT count this as a failed attempt.
                throw new BusinessException(
                        "Two-factor authentication code required", HttpStatus.UNAUTHORIZED);
            }
            // Accept either a live TOTP code or a single-use backup code.
            boolean accepted = totpService.verifyCode(user.getTotpSecret(), request.totpCode())
                    || consumeBackupCode(user, request.totpCode());
            if (!accepted) {
                // A wrong code is a failed attempt so codes can't be brute-forced.
                loginAttemptService.recordFailure(request.email());
                throw new BusinessException("Invalid two-factor code", HttpStatus.UNAUTHORIZED);
            }
        }
        loginAttemptService.recordSuccess(request.email());
        return buildAuthResponse(user);
    }

    /**
     * Begin 2FA setup: generate and persist a secret (not yet active) and return it plus an
     * {@code otpauth://} URI for QR display. 2FA only takes effect once the user confirms a
     * code via {@link #enableTwoFactor}.
     */
    @Transactional
    public TwoFactorSetupResponse setupTwoFactor(String email) {
        User user = requireUser(email);
        if (user.isTotpEnabled()) {
            throw new BusinessException(
                    "Two-factor authentication is already enabled", HttpStatus.CONFLICT);
        }
        String secret = totpService.generateSecret();
        user.setTotpSecret(secret);
        userRepository.save(user);
        return new TwoFactorSetupResponse(secret, totpService.buildOtpAuthUri(user.getEmail(), secret));
    }

    /**
     * Confirm setup by verifying a code against the pending secret, activate 2FA, and issue a
     * fresh set of single-use backup codes (returned in plaintext exactly once).
     */
    @Transactional
    public TwoFactorBackupCodesResponse enableTwoFactor(String email, String code) {
        User user = requireUser(email);
        if (user.isTotpEnabled()) {
            throw new BusinessException(
                    "Two-factor authentication is already enabled", HttpStatus.CONFLICT);
        }
        if (user.getTotpSecret() == null) {
            throw new BusinessException(
                    "Start two-factor setup before enabling it", HttpStatus.BAD_REQUEST);
        }
        if (!totpService.verifyCode(user.getTotpSecret(), code)) {
            throw new BusinessException("Invalid two-factor code", HttpStatus.UNAUTHORIZED);
        }
        user.setTotpEnabled(true);
        userRepository.save(user);
        return new TwoFactorBackupCodesResponse(issueBackupCodes(user));
    }

    /** Replace the user's backup codes after verifying a current TOTP code. */
    @Transactional
    public TwoFactorBackupCodesResponse regenerateBackupCodes(String email, String code) {
        User user = requireUser(email);
        if (!user.isTotpEnabled()) {
            throw new BusinessException(
                    "Two-factor authentication is not enabled", HttpStatus.BAD_REQUEST);
        }
        if (!totpService.verifyCode(user.getTotpSecret(), code)) {
            throw new BusinessException("Invalid two-factor code", HttpStatus.UNAUTHORIZED);
        }
        return new TwoFactorBackupCodesResponse(issueBackupCodes(user));
    }

    /** Turn 2FA off after verifying a current code; clears the stored secret and backup codes. */
    @Transactional
    public void disableTwoFactor(String email, String code) {
        User user = requireUser(email);
        if (!user.isTotpEnabled()) {
            throw new BusinessException(
                    "Two-factor authentication is not enabled", HttpStatus.BAD_REQUEST);
        }
        if (!totpService.verifyCode(user.getTotpSecret(), code)
                && !consumeBackupCode(user, code)) {
            throw new BusinessException("Invalid two-factor code", HttpStatus.UNAUTHORIZED);
        }
        user.setTotpEnabled(false);
        user.setTotpSecret(null);
        backupCodeRepository.deleteByUserId(user.getId());
        // Revoke existing sessions so a stolen token can't outlive the security change.
        user.setTokenVersion(user.getTokenVersion() + 1);
        userRepository.save(user);
    }

    public TwoFactorStatusResponse twoFactorStatus(String email) {
        User user = requireUser(email);
        long remaining = user.isTotpEnabled()
                ? backupCodeRepository.countByUserIdAndUsedFalse(user.getId()) : 0;
        return new TwoFactorStatusResponse(user.isTotpEnabled(), (int) remaining);
    }

    /** Wipe any existing codes and generate {@value #BACKUP_CODE_COUNT} new ones (hashes stored). */
    private List<String> issueBackupCodes(User user) {
        backupCodeRepository.deleteByUserId(user.getId());
        List<String> plaintext = new ArrayList<>();
        for (int i = 0; i < BACKUP_CODE_COUNT; i++) {
            String raw = randomBackupCode();
            // Display with a dash for readability; hash the normalized (dash-free) form.
            plaintext.add(raw.substring(0, 5) + "-" + raw.substring(5));
            backupCodeRepository.save(UserBackupCode.builder()
                    .userId(user.getId())
                    .codeHash(passwordEncoder.encode(raw))
                    .used(false)
                    .build());
        }
        return plaintext;
    }

    /** Match {@code input} against the user's unused codes; consume and return true on a hit. */
    private boolean consumeBackupCode(User user, String input) {
        String normalized = input.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            return false;
        }
        for (UserBackupCode bc : backupCodeRepository.findByUserIdAndUsedFalse(user.getId())) {
            if (passwordEncoder.matches(normalized, bc.getCodeHash())) {
                bc.setUsed(true);
                backupCodeRepository.save(bc);
                return true;
            }
        }
        return false;
    }

    private String randomBackupCode() {
        StringBuilder sb = new StringBuilder(BACKUP_CODE_LEN);
        for (int i = 0; i < BACKUP_CODE_LEN; i++) {
            sb.append(BACKUP_ALPHABET.charAt(secureRandom.nextInt(BACKUP_ALPHABET.length())));
        }
        return sb.toString();
    }

    /**
     * Verify a Google ID token issued by the browser-side GSI flow, then find or create the
     * corresponding local user and return our own JWT pair.
     */
    @Transactional
    public AuthResponse googleAuth(String idToken) {
        if (googleClientId == null || googleClientId.isBlank()) {
            throw new BusinessException(
                    "Google login is not configured on this server. Set GOOGLE_CLIENT_ID.",
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
        GoogleTokenInfo info;
        try {
            info = restTemplate.getForObject(
                    "https://oauth2.googleapis.com/tokeninfo?id_token=" + idToken,
                    GoogleTokenInfo.class);
        } catch (RestClientException ex) {
            throw new BusinessException("Invalid Google token", HttpStatus.UNAUTHORIZED);
        }
        if (info == null || !googleClientId.equals(info.aud())) {
            throw new BusinessException("Google token audience mismatch", HttpStatus.UNAUTHORIZED);
        }
        if (!"true".equalsIgnoreCase(info.emailVerified())) {
            throw new BusinessException("Google account email is not verified", HttpStatus.UNAUTHORIZED);
        }

        User user = userRepository.findByEmail(info.email()).orElseGet(() -> {
            User newUser = User.builder()
                    .email(info.email())
                    .name(info.name() != null ? info.name() : info.email())
                    .googleId(info.sub())
                    .build();
            return userRepository.save(newUser);
        });

        // Backfill googleId for accounts that originally registered with email/password.
        if (user.getGoogleId() == null) {
            user.setGoogleId(info.sub());
            userRepository.save(user);
        }

        return buildAuthResponse(user);
    }

    /**
     * Start a password reset: generate a single-use token, store only its hash + expiry, and
     * (in dev) return the raw token. Always returns the same generic message regardless of whether
     * the email exists, so this endpoint can't be used to enumerate accounts.
     */
    @Transactional
    public ForgotPasswordResponse requestPasswordReset(String email) {
        String genericMessage = "If an account exists for that email, a password reset link has been sent.";
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            return new ForgotPasswordResponse(genericMessage, null);
        }
        // 32 random bytes, URL-safe base64 — high entropy, safe in a link.
        byte[] raw = new byte[32];
        secureRandom.nextBytes(raw);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);

        user.setPasswordResetTokenHash(passwordEncoder.encode(token));
        user.setPasswordResetExpiresAt(LocalDateTime.now().plusMinutes(resetExpiryMinutes));
        userRepository.save(user);

        // TODO: when an email service is configured, email the reset link instead of exposing it.
        return new ForgotPasswordResponse(genericMessage, exposeResetToken ? token : null);
    }

    /**
     * Complete a password reset: match the token against every user with a live (unexpired) reset
     * token, set the new password, revoke existing sessions, and clear the reset token.
     */
    @Transactional
    public void resetPassword(String token, String newPassword) {
        LocalDateTime now = LocalDateTime.now();
        User match = null;
        for (User u : userRepository.findByPasswordResetExpiresAtAfter(now)) {
            if (u.getPasswordResetTokenHash() != null
                    && passwordEncoder.matches(token, u.getPasswordResetTokenHash())) {
                match = u;
                break;
            }
        }
        if (match == null) {
            throw new BusinessException("Invalid or expired password reset token", HttpStatus.BAD_REQUEST);
        }
        match.setPasswordHash(passwordEncoder.encode(newPassword));
        match.setPasswordResetTokenHash(null);
        match.setPasswordResetExpiresAt(null);
        // Revoke existing sessions so any stolen token can't outlive the password change.
        match.setTokenVersion(match.getTokenVersion() + 1);
        userRepository.save(match);
    }

    private User requireUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException("User not found", HttpStatus.NOT_FOUND));
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        if (!tokenProvider.validateToken(request.refreshToken())) {
            throw new BusinessException("Invalid refresh token", HttpStatus.UNAUTHORIZED);
        }
        Claims claims = tokenProvider.parseToken(request.refreshToken());
        if (!tokenProvider.isRefreshToken(claims)) {
            throw new BusinessException("Not a refresh token", HttpStatus.UNAUTHORIZED);
        }
        User user = userRepository.findByEmail(claims.getSubject())
                .orElseThrow(() -> new BusinessException("User not found", HttpStatus.NOT_FOUND));
        if (user.getTokenVersion() != tokenProvider.getTokenVersion(claims)) {
            throw new BusinessException("Token has been revoked", HttpStatus.UNAUTHORIZED);
        }
        return buildAuthResponse(user);
    }

    @Transactional
    public void logout(String email) {
        userRepository.findByEmail(email).ifPresent(user -> {
            user.setTokenVersion(user.getTokenVersion() + 1);
            userRepository.save(user);
        });
    }

    private AuthResponse buildAuthResponse(User user) {
        String accessToken = tokenProvider.generateAccessToken(user.getEmail(), user.getTokenVersion());
        String refreshToken = tokenProvider.generateRefreshToken(user.getEmail(), user.getTokenVersion());
        return new AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                86400L,
                new AuthResponse.UserInfo(user.getId(), user.getEmail(), user.getName(), user.getRole(), user.getBaseCurrency())
        );
    }
}
