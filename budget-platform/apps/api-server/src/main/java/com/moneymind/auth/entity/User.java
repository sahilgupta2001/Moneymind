package com.moneymind.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "users")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash")
    private String passwordHash;

    /** Google OAuth2 subject ID — non-null for Google-authenticated accounts. */
    @Column(name = "google_id", length = 255)
    private String googleId;

    private String name;

    @Column(nullable = false)
    @Builder.Default
    private String role = "USER";

    /** Base / reporting currency — all multi-currency totals are converted into this. */
    @Column(name = "base_currency", nullable = false, length = 3)
    @Builder.Default
    private String baseCurrency = "USD";

    @Column(nullable = false)
    @Builder.Default
    private boolean enabled = true;

    @Column(name = "token_version", nullable = false)
    @Builder.Default
    private int tokenVersion = 0;

    /** Base32 TOTP secret; null until the user begins 2FA setup. */
    @Column(name = "totp_secret", length = 64)
    private String totpSecret;

    /** True only once the user has confirmed a code; only then is 2FA required at login. */
    @Column(name = "totp_enabled", nullable = false)
    @Builder.Default
    private boolean totpEnabled = false;

    /** Long-lived API key the Smart Import webhook authenticates with; null until generated. */
    @Column(name = "ingest_api_key", length = 255)
    private String ingestApiKey;

    /** BCrypt hash of the active password-reset token; null when no reset is pending. */
    @Column(name = "password_reset_token_hash", length = 255)
    private String passwordResetTokenHash;

    /** When the active password-reset token expires; null when no reset is pending. */
    @Column(name = "password_reset_expires_at")
    private LocalDateTime passwordResetExpiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void prePersist() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = LocalDateTime.now();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override
    public String getPassword() {
        // Google-only users have no password; return empty string so BCrypt never matches.
        return passwordHash != null ? passwordHash : "";
    }

    @Override
    public String getUsername() {
        return email;
    }
}
