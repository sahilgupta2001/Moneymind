package com.moneymind.journal.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record JournalEntryResponse(
        Long id,
        LocalDate entryDate,
        String narration,
        String sourceType,
        List<LineResponse> lines
) {
    public record LineResponse(Long accountId, String accountName, BigDecimal debit, BigDecimal credit) {}
}
