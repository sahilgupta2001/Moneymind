package com.moneymind.rag.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request to chunk, embed, and store a piece of text in the user's knowledge base.
 * {@code sourceType} groups entries (e.g. NOTE); {@code sourceId} optionally identifies the
 * originating record so it can be re-ingested or deleted as a unit.
 */
public record IngestRequest(
        @NotBlank @Size(max = 40) String sourceType,
        @Size(max = 100) String sourceId,
        @NotBlank @Size(max = 100_000) String text) {
}
