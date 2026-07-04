package com.moneymind.gst2b.dto;

import java.math.BigDecimal;
import java.util.List;

/** GSTR-2B ITC register with reconciliation status. */
public record Gst2bSummaryResponse(
        List<Gst2bResponse> entries,
        BigDecimal totalItc,
        BigDecimal matchedItc,
        BigDecimal pendingItc,
        int pendingCount
) {}
