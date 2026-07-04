package com.moneymind.compliance.dto;

import java.time.LocalDate;

/** An upcoming statutory due date for the compliance calendar. */
public record ComplianceDueItem(
        String key,
        String title,
        String category,   // GST | TDS | INCOME_TAX | ROC | PAYROLL
        LocalDate dueDate,
        long daysUntil
) {}
