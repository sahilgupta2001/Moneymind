package com.moneymind.rag.dto;

import java.util.List;

public record IngestResponse(
        int chunksCreated,
        List<Long> chunkIds,
        String model,
        int dimension) {
}
