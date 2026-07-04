package com.moneymind.auth.dto;

/**
 * Two-factor status for the user: whether it's enabled, and how many single-use backup codes
 * remain (0 when disabled) so the UI can nudge regeneration as they run low.
 */
public record TwoFactorStatusResponse(boolean enabled, int remainingBackupCodes) {}
