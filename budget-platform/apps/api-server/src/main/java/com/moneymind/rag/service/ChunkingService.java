package com.moneymind.rag.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits arbitrary text into overlapping chunks for embedding (Phase 17 RAG Foundation).
 *
 * <p>Strategy: greedily pack whole paragraphs/sentences up to {@code maxChars}; when a
 * single piece is larger than the limit it is hard-split. Consecutive chunks share a
 * trailing {@code overlapChars} window so context that straddles a boundary is still
 * retrievable. Sizes are character-based (cheap and language-agnostic) rather than true
 * tokens; {@code tokenCount} elsewhere is a word-count approximation.
 */
@Service
public class ChunkingService {

    private final int maxChars;
    private final int overlapChars;

    public ChunkingService(
            @Value("${app.rag.chunk.max-chars:800}") int maxChars,
            @Value("${app.rag.chunk.overlap-chars:120}") int overlapChars) {
        this.maxChars = Math.max(1, maxChars);
        // Overlap must be smaller than the chunk size or we could never make progress.
        this.overlapChars = Math.max(0, Math.min(overlapChars, this.maxChars - 1));
    }

    public List<String> chunk(String text) {
        return chunk(text, maxChars, overlapChars);
    }

    public List<String> chunk(String text, int max, int overlap) {
        List<String> chunks = new ArrayList<>();
        if (text == null) {
            return chunks;
        }
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n').strip();
        if (normalized.isEmpty()) {
            return chunks;
        }
        max = Math.max(1, max);
        overlap = Math.max(0, Math.min(overlap, max - 1));

        List<String> pieces = splitIntoPieces(normalized);
        StringBuilder current = new StringBuilder();
        for (String piece : pieces) {
            if (piece.length() > max) {
                // Flush what we have, then hard-split the oversized piece.
                if (current.length() > 0) {
                    chunks.add(current.toString().strip());
                    current.setLength(0);
                }
                for (int i = 0; i < piece.length(); i += max) {
                    chunks.add(piece.substring(i, Math.min(piece.length(), i + max)).strip());
                }
                continue;
            }
            int sep = current.length() == 0 ? 0 : 1;
            if (current.length() + sep + piece.length() > max) {
                chunks.add(current.toString().strip());
                current.setLength(0);
            }
            if (current.length() > 0) {
                current.append(' ');
            }
            current.append(piece);
        }
        if (current.length() > 0) {
            chunks.add(current.toString().strip());
        }

        chunks.removeIf(String::isEmpty);
        return overlap > 0 ? applyOverlap(chunks, overlap) : chunks;
    }

    /** Approximate token count used for stored metadata (whitespace-delimited words). */
    public int estimateTokens(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        return text.strip().split("\\s+").length;
    }

    private static List<String> splitIntoPieces(String text) {
        List<String> pieces = new ArrayList<>();
        for (String paragraph : text.split("\n{2,}")) {
            String p = paragraph.strip();
            if (p.isEmpty()) {
                continue;
            }
            // Split paragraphs into sentences so packing has finer-grained units.
            for (String sentence : p.split("(?<=[.!?])\\s+|\\n")) {
                String s = sentence.strip();
                if (!s.isEmpty()) {
                    pieces.add(s);
                }
            }
        }
        return pieces;
    }

    /** Prepends the tail of the previous chunk to each subsequent chunk. */
    private static List<String> applyOverlap(List<String> chunks, int overlap) {
        if (chunks.size() <= 1) {
            return chunks;
        }
        List<String> result = new ArrayList<>(chunks.size());
        result.add(chunks.get(0));
        for (int i = 1; i < chunks.size(); i++) {
            String prev = chunks.get(i - 1);
            String tail = prev.length() <= overlap ? prev : prev.substring(prev.length() - overlap);
            result.add((tail + " " + chunks.get(i)).strip());
        }
        return result;
    }
}
