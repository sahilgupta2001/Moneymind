package com.moneymind.ai.service;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.ThinkingConfigAdaptive;
import com.moneymind.ai.dto.AiAnswerResponse;
import com.moneymind.ai.dto.InsightsResponse;
import com.moneymind.apiserver.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * AI/Insights (Phase 12): natural-language Q&A and auto-generated insights over the
 * user's own finances, powered by Claude via the official Anthropic Java SDK.
 *
 * <p>Grounding is done by {@link FinanceContextService}: the user's data snapshot is
 * placed in the system prompt and the model is instructed to answer only from it.
 * The API key is read from the {@code ANTHROPIC_API_KEY} environment variable; if it
 * is absent the feature degrades gracefully (503 with a clear message) instead of
 * breaking the app.
 */
@Service
public class AiService {

    private static final Logger log = LoggerFactory.getLogger(AiService.class);

    private final FinanceContextService contextService;
    private final String apiKey;
    private final String model;
    private final long maxTokens;

    private volatile AnthropicClient client;

    public AiService(
            FinanceContextService contextService,
            @Value("${ANTHROPIC_API_KEY:}") String apiKey,
            @Value("${app.ai.model:claude-opus-4-8}") String model,
            @Value("${app.ai.max-tokens:4096}") long maxTokens) {
        this.contextService = contextService;
        this.apiKey = apiKey;
        this.model = model;
        this.maxTokens = maxTokens;
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    public AiAnswerResponse ask(Long userId, String question) {
        String system = systemPrompt(contextService.buildSnapshot(userId));
        return new AiAnswerResponse(call(system, question));
    }

    public InsightsResponse insights(Long userId) {
        String system = systemPrompt(contextService.buildSnapshot(userId));
        String prompt = """
                Give me 3 to 5 specific, actionable insights about my money based on the snapshot.
                Put each insight on its own line, starting with "- ".
                Focus on spending patterns, budget status, savings-goal progress, and notable month-over-month changes.
                Reference the actual numbers from the snapshot. Do not include any preamble or closing remarks.""";
        String text = call(system, prompt);
        List<String> insights = Arrays.stream(text.split("\\R"))
                .map(s -> s.replaceFirst("^\\s*[-*•]\\s*", "").trim())
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
        if (insights.isEmpty()) {
            insights = List.of(text);
        }
        return new InsightsResponse(insights);
    }

    private String systemPrompt(String snapshot) {
        return """
                You are MoneyMind's personal finance assistant for a single user.
                Answer using ONLY the data in the financial snapshot below.
                - If the snapshot does not contain the answer, say you don't have that information rather than guessing.
                - Use the figures and currency exactly as they appear in the snapshot.
                - Be concise and direct. Respond in plain text with no preamble and no commentary about your reasoning.
                - You offer observations about the user's own data; you are not giving regulated financial advice.

                """ + snapshot;
    }

    private String call(String system, String userMessage) {
        AnthropicClient anthropic = client();
        MessageCreateParams params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(maxTokens)
                .thinking(ThinkingConfigAdaptive.builder().build())
                .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.MEDIUM).build())
                .system(system)
                .addUserMessage(userMessage)
                .build();
        try {
            Message response = anthropic.messages().create(params);
            String text = response.content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(tb -> tb.text())
                    .collect(Collectors.joining("\n"))
                    .trim();
            return text.isBlank()
                    ? "I couldn't generate a response for that — please try rephrasing your question."
                    : text;
        } catch (RuntimeException e) {
            log.error("Anthropic API call failed", e);
            throw new BusinessException(
                    "The AI service is temporarily unavailable. Please try again in a moment.",
                    HttpStatus.BAD_GATEWAY);
        }
    }

    /** Lazily builds the SDK client. Throws a clear 503 when no API key is configured. */
    private AnthropicClient client() {
        AnthropicClient c = client;
        if (c == null) {
            synchronized (this) {
                c = client;
                if (c == null) {
                    if (!isConfigured()) {
                        throw new BusinessException(
                                "AI features are not configured. Set the ANTHROPIC_API_KEY environment variable "
                                        + "on the backend and restart it.",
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
