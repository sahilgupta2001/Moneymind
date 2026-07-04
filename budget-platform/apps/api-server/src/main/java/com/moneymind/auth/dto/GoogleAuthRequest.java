package com.moneymind.auth.dto;

import jakarta.validation.constraints.NotBlank;

/** Carries the Google ID token issued by the browser-side Google Identity Services flow. */
public record GoogleAuthRequest(@NotBlank String credential) {}
