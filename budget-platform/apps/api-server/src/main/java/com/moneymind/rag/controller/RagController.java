package com.moneymind.rag.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.rag.dto.*;
import com.moneymind.rag.service.RagService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * RAG foundation API (Phase 17): manage the user's knowledge base and run semantic search
 * over it. No LLM is involved here — this is the retrieval substrate the assistant uses.
 */
@RestController
@RequestMapping("/rag")
@RequiredArgsConstructor
public class RagController {

    private final RagService ragService;

    @GetMapping("/stats")
    public ResponseEntity<RagStatsResponse> stats(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ragService.stats(user.getId()));
    }

    @PostMapping("/ingest")
    public ResponseEntity<IngestResponse> ingest(
            @AuthenticationPrincipal User user, @Valid @RequestBody IngestRequest request) {
        return ResponseEntity.ok(
                ragService.ingest(user.getId(), request.sourceType(), request.sourceId(), request.text()));
    }

    @PostMapping("/retrieve")
    public ResponseEntity<List<RetrievedChunkResponse>> retrieve(
            @AuthenticationPrincipal User user, @Valid @RequestBody RetrieveRequest request) {
        return ResponseEntity.ok(ragService.retrieve(user.getId(), request.query(), request.topK()));
    }

    @GetMapping("/chunks")
    public ResponseEntity<List<ChunkResponse>> chunks(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ragService.listChunks(user.getId()));
    }

    /**
     * Deletes knowledge-base chunks. With no params it clears everything for the user; with
     * both {@code sourceType} and {@code sourceId} it removes just that source's chunks.
     */
    @DeleteMapping("/chunks")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String sourceType,
            @RequestParam(required = false) String sourceId) {
        if (sourceType != null && sourceId != null) {
            ragService.deleteSource(user.getId(), sourceType, sourceId);
        } else {
            ragService.clear(user.getId());
        }
        return ResponseEntity.noContent().build();
    }
}
