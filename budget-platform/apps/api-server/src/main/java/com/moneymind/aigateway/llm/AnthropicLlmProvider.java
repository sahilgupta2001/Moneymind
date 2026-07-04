package com.moneymind.aigateway.llm;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.ThinkingConfigAdaptive;
import com.moneymind.apiserver.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/**
 * Real LLM provider backed by Claude via the official Anthropic Java SDK (Phase 18).
 *
 * <p>Used by the gateway whenever {@code ANTHROPIC_API_KEY} is set; otherwise the gateway
 * falls back to {@link EchoLlmProvider}. The client is built lazily and the key never
 * leaves the backend. Mirrors the lazy-client / graceful-degradation pattern already used
 * by the Phase 12 insights service.
 */
@Component
public class AnthropicLlmProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(AnthropicLlmProvider.class);

    private final String apiKey;
    private final String model;
    private final long defaultMaxTokens;

    private volatile AnthropicClient client;

    public AnthropicLlmProvider(
            @Value("${ANTHROPIC_API_KEY:}") String apiKey,
            @Value("${app.ai.model:claude-opus-4-8}") String model,
            @Value("${app.ai.max-tokens:4096}") long defaultMaxTokens) {
        this.apiKey = apiKey;
        this.model = model;
        this.defaultMaxTokens = defaultMaxTokens;
    }

    @Override
    public String name() {
        return "anthropic";
    }

    @Override
    public String model() {
        return model;
    }

    @Override
    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    @Override
    public LlmResponse generate(LlmRequest request) {
        long maxTokens = request.maxTokens() > 0 ? request.maxTokens() : defaultMaxTokens;
        MessageCreateParams.Builder params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(maxTokens)
                .thinking(ThinkingConfigAdaptive.builder().build())
                .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.MEDIUM).build());
        if (request.system() != null && !request.system().isBlank()) {
            params.system(request.system());
        }
        for (LlmMessage m : request.messages()) {
            if (m.role() == LlmMessage.Role.ASSISTANT) {
                params.addAssistantMessage(m.content());
            } else {
                params.addUserMessage(m.content());
            }
        }

        try {
            Message response = client().messages().create(params.build());
            String text = response.content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(tb -> tb.text())
                    .collect(Collectors.joining("\n"))
                    .trim();
            if (text.isBlank()) {
                text = "I couldn't generate a response for that — please try rephrasing.";
            }
            return new LlmResponse(text, model);
        } catch (RuntimeException e) {
            log.error("Anthropic API call failed", e);
            throw new BusinessException(
                    "The AI service is temporarily unavailable. Please try again in a moment.",
                    HttpStatus.BAD_GATEWAY);
        }
    }

    private AnthropicClient client() {
        AnthropicClient c = client;
        if (c == null) {
            synchronized (this) {
                c = client;
                if (c == null) {
                    if (!isConfigured()) {
                        throw new BusinessException(
                                "AI features are not configured. Set the ANTHROPIC_API_KEY environment "
                                        + "variable on the backend and restart it.",
                                HttpStatus.SERVICE_UNAVAILABLE);
                    }
                    c = AnthropicOkHttpClient.builder().apiKey(apiKey).build();
                    client = c;
                }
            }
        }
        return c;
    }
}
