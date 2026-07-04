package com.moneymind.journal.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** A manual journal entry: a balanced set of debit/credit lines against ledger accounts. */
public record ManualJournalRequest(
        @NotNull LocalDate entryDate,
        @Size(max = 500) String narration,
        @NotEmpty List<Line> lines
) {
    public record Line(
            @NotNull Long accountId,
            @PositiveOrZero BigDecimal debit,
            @PositiveOrZero BigDecimal credit
    ) {}
}
