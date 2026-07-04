package com.moneymind.paymentimport.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Raw payment message text to parse and stage (used by both paste and webhook). */
public record ParseMessageRequest(@NotBlank @Size(max = 2000) String rawText) {}
