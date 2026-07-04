package com.moneymind.aigateway.llm;

/**
 * Abstraction over a large-language-model backend (Phase 18 AI Gateway).
 *
 * <p>The gateway depends only on this interface, never on a concrete SDK, so providers can
 * be swapped or added without touching conversation/prompt logic. Phase 18 ships two
 * implementations: a real Anthropic-backed one and a local echo fallback used when no API
 * key is configured (so the whole gateway is exercisable without any external call).
 */
public interface LlmProvider {

    /** Short identifier of this provider, e.g. {@code "anthropic"} or {@code "echo"}. */
    String name();

    /** The model id this provider would use, for display and message metadata. */
    String model();

    /** Whether this provider is ready to serve real completions (e.g. has credentials). */
    boolean isConfigured();

    /** Produces a completion for the given request. */
    LlmResponse generate(LlmRequest request);
}
