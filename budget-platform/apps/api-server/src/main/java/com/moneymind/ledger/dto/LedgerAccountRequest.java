package com.moneymind.ledger.dto;

import com.moneymind.ledger.entity.AccountType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Create a manual ledger account (e.g. Depreciation, Accumulated Depreciation). */
public record LedgerAccountRequest(
        @NotBlank @Size(max = 150) String name,
        @NotNull AccountType accountType,
        @Size(max = 60) String groupName
) {}
