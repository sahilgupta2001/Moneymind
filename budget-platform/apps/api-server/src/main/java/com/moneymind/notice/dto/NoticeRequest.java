package com.moneymind.notice.dto;

import com.moneymind.notice.entity.NoticeCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record NoticeRequest(
        @NotBlank @Size(max = 200) String title,
        @NotNull NoticeCategory category,
        @Size(max = 80) String referenceNumber,
        @Size(max = 150) String authority,
        LocalDate receivedDate,
        LocalDate dueDate,
        @PositiveOrZero BigDecimal amount,
        @Size(max = 1000) String notes
) {}
