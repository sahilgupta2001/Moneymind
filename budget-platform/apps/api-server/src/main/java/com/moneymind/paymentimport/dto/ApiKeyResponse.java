package com.moneymind.paymentimport.dto;

/** The user's Smart Import webhook key plus the path to POST messages to. */
public record ApiKeyResponse(String apiKey, String ingestPath) {}
