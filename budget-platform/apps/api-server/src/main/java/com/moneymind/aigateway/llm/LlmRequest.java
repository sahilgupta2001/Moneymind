package com.moneymind.aigateway.llm;

import java.util.List;

/**
 * A provider-agnostic completion request: a system prompt plus the ordered conversation
 * turns. {@code maxTokens <= 0} lets the provider use its configured default.
 */
public record LlmRequest(String system, List<LlmMessage> messages, long maxTokens) {

    public LlmRequest(String system, List<LlmMessage> messages) {
        this(system, messages, 0);
    }
}
