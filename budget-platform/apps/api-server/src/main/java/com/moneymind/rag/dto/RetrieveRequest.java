package com.moneymind.rag.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Semantic-search request: returns the {@code topK} chunks most similar to {@code query}. */
public record RetrieveRequest(
        @NotBlank @Size(max = 2_000) String query,
        @Min(1) @Max(50) Integer topK) {
}
