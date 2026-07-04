package com.moneymind.notice.dto;

import com.moneymind.notice.entity.Notice;
import com.moneymind.notice.entity.NoticeCategory;
import com.moneymind.notice.entity.NoticeStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record NoticeResponse(
        Long id,
        String title,
        NoticeCategory category,
        String referenceNumber,
        String authority,
        LocalDate receivedDate,
        LocalDate dueDate,
        BigDecimal amount,
        NoticeStatus status,
        boolean overdue,
        String notes
) {
    public static NoticeResponse from(Notice n, LocalDate today) {
        boolean overdue = n.getStatus() != NoticeStatus.CLOSED
                && n.getDueDate() != null && n.getDueDate().isBefore(today);
        return new NoticeResponse(n.getId(), n.getTitle(), n.getCategory(), n.getReferenceNumber(),
                n.getAuthority(), n.getReceivedDate(), n.getDueDate(), n.getAmount(), n.getStatus(),
                overdue, n.getNotes());
    }
}
