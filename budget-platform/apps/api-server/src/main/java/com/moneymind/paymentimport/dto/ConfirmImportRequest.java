package com.moneymind.paymentimport.dto;

import jakarta.validation.constraints.NotNull;

/** Confirms a staged import into a real transaction. categoryId is optional. */
public record ConfirmImportRequest(@NotNull Long walletId, Long categoryId) {}
