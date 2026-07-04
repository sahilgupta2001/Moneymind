package com.moneymind.auth.dto;

import jakarta.validation.constraints.NotBlank;

/** A TOTP code submitted to enable or disable two-factor authentication. */
public record TwoFactorVerifyRequest(
        @NotBlank String code
) {}
