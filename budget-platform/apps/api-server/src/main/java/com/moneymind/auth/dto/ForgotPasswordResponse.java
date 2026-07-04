package com.moneymind.auth.dto;

/**
 * Always returns a generic message (we never reveal whether an email exists). In dev, when
 * {@code app.password-reset.expose-token=true}, {@code resetToken} carries the raw token so the
 * flow is testable without an email service; in production it stays null and the token is emailed.
 */
public record ForgotPasswordResponse(String message, String resetToken) {}
