package com.moneymind.aigateway.llm;

/** The provider's reply plus the model id that produced it (stored on the message). */
public record LlmResponse(String content, String model) {
}
