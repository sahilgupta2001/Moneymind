package com.moneymind.auth.repository;

import com.moneymind.auth.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);

    /** Users with a still-valid (unexpired) password-reset token. */
    List<User> findByPasswordResetExpiresAtAfter(LocalDateTime time);

    /** Resolve the user that owns a Smart Import webhook API key. */
    Optional<User> findByIngestApiKey(String ingestApiKey);
}
