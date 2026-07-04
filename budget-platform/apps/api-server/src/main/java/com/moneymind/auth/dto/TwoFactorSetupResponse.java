package com.moneymind.auth.dto;

/**
 * Returned when a user starts 2FA setup. {@code secret} is shown for manual entry and
 * {@code otpauthUri} is rendered as a QR code by the frontend. 2FA is not active until the
 * user confirms a generated code via the enable endpoint.
 */
public record TwoFactorSetupResponse(String secret, String otpauthUri) {}
