package com.moneymind.aigateway.llm;

/**
 * A single turn passed to an {@link LlmProvider}. Provider-agnostic: the gateway speaks in
 * these, each provider translates them to its own SDK shape.
 */
public record LlmMessage(Role role, String content) {

    public enum Role {
        USER,
        ASSISTANT
    }

    public static LlmMessage user(String content) {
        return new LlmMessage(Role.USER, content);
    }

    public static LlmMessage assistant(String content) {
        return new LlmMessage(Role.ASSISTANT, content);
    }
}
