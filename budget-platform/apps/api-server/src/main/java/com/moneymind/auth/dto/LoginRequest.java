package com.moneymind.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password,
        // Optional: only required when the account has 2FA enabled. When the password is
        // correct but this is missing, login returns 401 "Two-factor authentication code
        // required" so the client knows to prompt for it.
        String totpCode
) {}
