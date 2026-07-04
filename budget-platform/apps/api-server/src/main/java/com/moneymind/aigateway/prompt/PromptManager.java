package com.moneymind.aigateway.prompt;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Centralises prompt construction for the gateway (Phase 18 AI Gateway).
 *
 * <p>Keeping prompt text in one place means providers and the orchestrator never hand-roll
 * system prompts. Phase 18 supplies the base assistant persona; Phase 19 passes grounding
 * context blocks (finance snapshot, retrieved RAG chunks) which are appended here so the
 * model is instructed to use them.
 */
@Component
public class PromptManager {

    private static final String BASE_SYSTEM = """
            You are MoneyMind's personal finance assistant for a single user.
            - Be concise, direct, and practical. Use plain text.
            - When grounding context is provided below, answer using it and do not invent
              figures it does not contain; if it lacks the answer, say so.
            - You offer observations about the user's own data; you do not give regulated
              financial advice.""";

    /** Base persona only — used when there is no extra grounding context. */
    public String systemPrompt() {
        return BASE_SYSTEM;
    }

    /** Base persona plus any grounding context blocks (each gets a labelled section). */
    public String systemPrompt(List<String> contextBlocks) {
        if (contextBlocks == null || contextBlocks.isEmpty()) {
            return BASE_SYSTEM;
        }
        StringBuilder sb = new StringBuilder(BASE_SYSTEM);
        sb.append("\n\n=== GROUNDING CONTEXT ===");
        for (String block : contextBlocks) {
            if (block != null && !block.isBlank()) {
                sb.append("\n\n").append(block.strip());
            }
        }
        return sb.toString();
    }

    /** Derives a short conversation title from the user's first message. */
    public String deriveTitle(String firstMessage) {
        if (firstMessage == null || firstMessage.isBlank()) {
            return "New conversation";
        }
        String oneLine = firstMessage.strip().replaceAll("\\s+", " ");
        return oneLine.length() <= 60 ? oneLine : oneLine.substring(0, 57) + "…";
    }
}
