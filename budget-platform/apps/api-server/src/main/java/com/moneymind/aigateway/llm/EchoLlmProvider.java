package com.moneymind.aigateway.llm;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Local, deterministic LLM provider that makes no external call (Phase 18 fallback).
 *
 * <p>Active whenever no API key is configured. It does not pretend to be intelligent: it
 * acknowledges the latest user message and reports what context it received, which proves
 * the full gateway pipeline (prompt assembly → provider call → conversation persistence)
 * works end-to-end without any credentials. Setting {@code ANTHROPIC_API_KEY} transparently
 * upgrades the gateway to {@link AnthropicLlmProvider}.
 */
@Component
public class EchoLlmProvider implements LlmProvider {

    private static final String MODEL = "echo-local";

    @Override
    public String name() {
        return "echo";
    }

    @Override
    public String model() {
        return MODEL;
    }

    @Override
    public boolean isConfigured() {
        return true; // always available; it is the no-credentials fallback
    }

    @Override
    public LlmResponse generate(LlmRequest request) {
        List<LlmMessage> messages = request.messages();
        String lastUser = messages.stream()
                .filter(m -> m.role() == LlmMessage.Role.USER)
                .reduce((a, b) -> b)
                .map(LlmMessage::content)
                .orElse("(no message)");

        long priorTurns = Math.max(0, messages.size() - 1);
        boolean hasContext = request.system() != null && !request.system().isBlank();

        String reply = "[Local assistant — no AI key configured]\n"
                + "I received: \"" + truncate(lastUser, 280) + "\"\n"
                + "Conversation memory: " + priorTurns + " earlier message(s) in context.\n"
                + "Grounding context: " + (hasContext ? "present" : "none") + ".\n"
                + "Set ANTHROPIC_API_KEY on the backend to get real answers from Claude.";

        return new LlmResponse(reply, MODEL);
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }
}
