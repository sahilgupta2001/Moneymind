package com.moneymind.assistant.service;

import com.moneymind.ai.service.FinanceContextService;
import com.moneymind.aigateway.llm.LlmProvider;
import com.moneymind.aigateway.service.AiGateway;
import com.moneymind.assistant.dto.AssistantChatResponse;
import com.moneymind.assistant.dto.AssistantSource;
import com.moneymind.assistant.dto.AssistantStatusResponse;
import com.moneymind.rag.dto.RetrievedChunkResponse;
import com.moneymind.rag.service.RagService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * The Financial Assistant (Phase 19): the conversational feature that finally sits on the
 * right foundation. Each turn is grounded with two context blocks before it reaches the model —
 *
 * <ol>
 *   <li><b>Live finance snapshot</b> (Phase 12 {@link FinanceContextService}) — the user's own
 *       wallets, budgets, goals and analytics, rebuilt fresh every turn so answers reflect
 *       current data.</li>
 *   <li><b>Knowledge-base excerpts</b> (Phase 17 {@link RagService}) — the most relevant chunks
 *       the user has ingested, retrieved by semantic similarity to their question.</li>
 * </ol>
 *
 * <p>Both blocks are handed to the Phase 18 {@link AiGateway}, which adds conversation memory,
 * picks the active provider (real Claude or the local echo fallback), and persists the turns.
 * This module owns no LLM client and no prompt assembly — it is purely the retrieval +
 * grounding layer, exactly the seam Phase 18 was built to expose.
 */
@Service
public class AssistantService {

    private final AiGateway aiGateway;
    private final FinanceContextService financeContextService;
    private final RagService ragService;
    private final int ragTopK;
    private final double ragMinScore;

    public AssistantService(
            AiGateway aiGateway,
            FinanceContextService financeContextService,
            RagService ragService,
            @Value("${app.assistant.rag-top-k:4}") int ragTopK,
            @Value("${app.assistant.rag-min-score:0.0}") double ragMinScore) {
        this.aiGateway = aiGateway;
        this.financeContextService = financeContextService;
        this.ragService = ragService;
        this.ragTopK = Math.max(1, ragTopK);
        this.ragMinScore = ragMinScore;
    }

    public AssistantStatusResponse status(Long userId) {
        LlmProvider provider = aiGateway.activeProvider();
        long chunks = ragService.stats(userId).chunkCount();
        return new AssistantStatusResponse(
                provider.name(),
                provider.model(),
                "anthropic".equals(provider.name()),
                true,
                chunks);
    }

    public AssistantChatResponse chat(Long userId, Long conversationId, String message) {
        // 1. Live finance snapshot — always available, rebuilt per turn.
        String snapshot = financeContextService.buildSnapshot(userId);
        boolean financeGrounded = snapshot != null && !snapshot.isBlank();

        // 2. Knowledge-base retrieval — keep only excerpts with real overlap to the question.
        List<RetrievedChunkResponse> retrieved = ragService.retrieve(userId, message, ragTopK).stream()
                .filter(c -> c.score() > ragMinScore)
                .toList();
        List<AssistantSource> sources = retrieved.stream().map(AssistantSource::from).toList();

        // 3. Assemble grounding blocks and let the gateway handle memory + the LLM call.
        List<String> contextBlocks = new ArrayList<>();
        if (financeGrounded) {
            contextBlocks.add(snapshot);
        }
        String knowledgeBlock = formatKnowledge(retrieved);
        if (knowledgeBlock != null) {
            contextBlocks.add(knowledgeBlock);
        }

        AiGateway.ChatResult result = aiGateway.chat(userId, conversationId, message, contextBlocks);

        return new AssistantChatResponse(
                result.conversationId(),
                result.title(),
                result.reply(),
                result.model(),
                result.provider(),
                financeGrounded,
                sources.size(),
                sources);
    }

    /** Renders retrieved excerpts (full content) as a labelled grounding section, or null when empty. */
    private String formatKnowledge(List<RetrievedChunkResponse> chunks) {
        if (chunks.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder(
                "=== KNOWLEDGE BASE EXCERPTS (most relevant to the question) ===");
        int n = 1;
        for (RetrievedChunkResponse c : chunks) {
            sb.append("\n\n[").append(n++).append("] ").append(label(c))
                    .append(" (relevance ").append(String.format("%.2f", c.score())).append("):\n")
                    .append(c.content() == null ? "" : c.content().strip());
        }
        return sb.toString();
    }

    private static String label(RetrievedChunkResponse c) {
        return c.sourceId() == null || c.sourceId().isBlank()
                ? c.sourceType()
                : c.sourceType() + "#" + c.sourceId();
    }
}
