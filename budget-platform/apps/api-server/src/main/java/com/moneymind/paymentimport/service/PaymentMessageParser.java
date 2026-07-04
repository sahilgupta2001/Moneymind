package com.moneymind.paymentimport.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.moneymind.aigateway.llm.LlmResponse;
import com.moneymind.aigateway.service.AiGateway;
import com.moneymind.paymentimport.entity.PaymentDirection;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns a free-text Google Pay / UPI / bank payment message into a {@link ParsedPayment}.
 *
 * <p>When the Anthropic provider is configured it asks the LLM for strict JSON (high quality,
 * handles any bank's wording). Otherwise — or if the LLM reply isn't usable — it falls back to
 * regex heuristics that cover the most common UPI SMS formats, so the feature works with no key.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentMessageParser {

    private final AiGateway aiGateway;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String PROMPT = """
            You extract structured data from a single bank / UPI / Google Pay payment message.
            Return ONLY a JSON object, no prose, with exactly these keys:
            {
              "amount": number,            // the transaction amount, no currency symbol
              "currency": string|null,     // ISO 4217 code if determinable (e.g. "INR","USD"), else null
              "direction": "DEBIT"|"CREDIT", // DEBIT if money left the account (paid/sent/spent), CREDIT if received
              "merchant": string|null,     // counterparty/merchant name or UPI handle, else null
              "date": string|null          // ISO yyyy-MM-dd if a date is present, else null
            }
            If the text is not a payment message, set amount to null.
            Message:
            """;

    public ParsedPayment parse(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return empty();
        }
        // Prefer the LLM only when a real provider is wired up; Echo would just return prose.
        if ("anthropic".equals(aiGateway.activeProvider().name())) {
            try {
                ParsedPayment llm = parseWithLlm(rawText);
                if (llm != null && llm.amount() != null) {
                    return llm;
                }
            } catch (Exception e) {
                log.debug("LLM payment parse failed, falling back to regex: {}", e.getMessage());
            }
        }
        return parseWithRegex(rawText);
    }

    // --- LLM path ---------------------------------------------------------

    private ParsedPayment parseWithLlm(String rawText) throws Exception {
        LlmResponse response = aiGateway.generate(List.of(), PROMPT + rawText);
        String json = extractJson(response.content());
        if (json == null) {
            return null;
        }
        JsonNode node = objectMapper.readTree(json);
        if (node.path("amount").isNull() || !node.hasNonNull("amount")) {
            return null;
        }
        BigDecimal amount = new BigDecimal(node.get("amount").asText()).abs();
        if (amount.signum() <= 0) {
            return null;
        }
        String currency = node.hasNonNull("currency") ? node.get("currency").asText().toUpperCase(Locale.ROOT) : null;
        PaymentDirection direction = "CREDIT".equalsIgnoreCase(node.path("direction").asText("DEBIT"))
                ? PaymentDirection.CREDIT : PaymentDirection.DEBIT;
        String merchant = node.hasNonNull("merchant") ? node.get("merchant").asText() : null;
        LocalDate date = parseIsoDate(node.hasNonNull("date") ? node.get("date").asText() : null);
        return new ParsedPayment(amount, currency, direction, trim(merchant), date, 0.9);
    }

    /** Pulls the first {...} block out of a possibly chatty reply. */
    private String extractJson(String text) {
        if (text == null) return null;
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        return (start >= 0 && end > start) ? text.substring(start, end + 1) : null;
    }

    private LocalDate parseIsoDate(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return LocalDate.parse(s.trim(), DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (Exception e) {
            return null;
        }
    }

    // --- Regex fallback ---------------------------------------------------

    // e.g. "Rs.500", "Rs 1,200.50", "INR 250", "₹99", "$12.99"
    private static final Pattern AMOUNT = Pattern.compile(
            "(?:(rs\\.?|inr|₹|\\$|€|£)\\s*)?([0-9][0-9,]*(?:\\.[0-9]{1,2})?)(?:\\s*(rs\\.?|inr|₹))?",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern CREDIT_WORDS = Pattern.compile(
            "\\b(credit(ed)?|received|added|refund(ed)?)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern DEBIT_WORDS = Pattern.compile(
            "\\b(debit(ed)?|paid|sent|spent|deducted|withdrawn|purchase)\\b", Pattern.CASE_INSENSITIVE);
    // counterparty after "to "/"at "/"from "
    private static final Pattern MERCHANT = Pattern.compile(
            "\\b(?:to|at|from)\\s+([A-Za-z0-9][A-Za-z0-9 &._@'-]{1,48}?)(?=\\s+(?:on|ref|upi|txn|a/c|via|using|dated)\\b|[.,;\\n]|$)",
            Pattern.CASE_INSENSITIVE);
    // dates like 24-06-26, 24/06/2026
    private static final Pattern DATE = Pattern.compile(
            "\\b(\\d{1,2})[/-](\\d{1,2})[/-](\\d{2,4})\\b");

    private ParsedPayment parseWithRegex(String text) {
        BigDecimal amount = null;
        String currency = null;
        Matcher am = AMOUNT.matcher(text);
        if (am.find()) {
            try {
                amount = new BigDecimal(am.group(2).replace(",", ""));
            } catch (NumberFormatException ignored) {
                // leave null
            }
            String sym = am.group(1) != null ? am.group(1) : am.group(3);
            currency = currencyFor(sym);
        }
        if (amount == null || amount.signum() <= 0) {
            return empty();
        }

        // Direction: explicit credit words win, else debit words, else default DEBIT (most UPI = payments).
        PaymentDirection direction = CREDIT_WORDS.matcher(text).find()
                ? PaymentDirection.CREDIT
                : PaymentDirection.DEBIT;
        // (DEBIT_WORDS referenced to keep intent clear; default already DEBIT.)
        if (direction == PaymentDirection.DEBIT && !DEBIT_WORDS.matcher(text).find()
                && CREDIT_WORDS.matcher(text).find()) {
            direction = PaymentDirection.CREDIT;
        }

        String merchant = null;
        Matcher mm = MERCHANT.matcher(text);
        if (mm.find()) {
            merchant = trim(mm.group(1));
        }

        LocalDate date = null;
        Matcher dm = DATE.matcher(text);
        if (dm.find()) {
            date = toDate(dm.group(1), dm.group(2), dm.group(3));
        }

        return new ParsedPayment(amount, currency, direction, merchant, date, 0.6);
    }

    private String currencyFor(String symbol) {
        if (symbol == null) return null;
        String s = symbol.toLowerCase(Locale.ROOT).trim();
        return switch (s) {
            case "rs", "rs.", "inr", "₹" -> "INR";
            case "$" -> "USD";
            case "€" -> "EUR";
            case "£" -> "GBP";
            default -> null;
        };
    }

    private LocalDate toDate(String d, String m, String y) {
        try {
            int day = Integer.parseInt(d);
            int month = Integer.parseInt(m);
            int year = Integer.parseInt(y);
            if (year < 100) year += 2000;
            return LocalDate.of(year, month, day);
        } catch (Exception e) {
            return null;
        }
    }

    private String trim(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : (t.length() > 255 ? t.substring(0, 255) : t);
    }

    private ParsedPayment empty() {
        return new ParsedPayment(null, null, PaymentDirection.DEBIT, null, null, 0.0);
    }
}
