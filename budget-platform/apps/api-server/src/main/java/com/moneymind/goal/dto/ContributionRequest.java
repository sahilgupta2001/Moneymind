package com.moneymind.goal.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Adjusts a goal's saved amount. A positive value contributes toward the goal;
 * a negative value withdraws. The resulting balance is clamped at zero.
 * If walletId is set, the wallet balance is adjusted by -amount (deduct on contribute, credit on withdraw).
 */
public record ContributionRequest(
        @NotNull BigDecimal amount,
        Long walletId
) {}
