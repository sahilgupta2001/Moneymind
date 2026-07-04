package com.moneymind.auth.repository;

import com.moneymind.auth.entity.UserBackupCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserBackupCodeRepository extends JpaRepository<UserBackupCode, Long> {

    /** Unused codes for a user — the candidates to match a redemption against. */
    List<UserBackupCode> findByUserIdAndUsedFalse(Long userId);

    /** How many recovery codes the user still has — surfaced in the UI as a warning. */
    long countByUserIdAndUsedFalse(Long userId);

    /** Wipe a user's codes before reissuing (regenerate) or when 2FA is disabled. */
    void deleteByUserId(Long userId);
}
