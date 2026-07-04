package com.moneymind.profile.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProfileRequest(
        @NotBlank String name,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 3, max = 3) String baseCurrency
) {}
