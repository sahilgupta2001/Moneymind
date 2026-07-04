package com.moneymind.loan.dto;

import com.moneymind.loan.entity.Loan;
import com.moneymind.loan.entity.LoanStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record LoanResponse(
        Long id,
        String borrower,
        BigDecimal amount,
        BigDecimal repaid,
        BigDecimal outstanding,
        LoanStatus status,
        LocalDate lentDate,
        LocalDate dueDate,
        String notes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static LoanResponse from(Loan loan) {
        BigDecimal outstanding = loan.getAmount().subtract(loan.getRepaid());
        if (outstanding.signum() < 0) outstanding = BigDecimal.ZERO;
        return new LoanResponse(
                loan.getId(),
                loan.getBorrower(),
                loan.getAmount(),
                loan.getRepaid(),
                outstanding,
                loan.getStatus(),
                loan.getLentDate(),
                loan.getDueDate(),
                loan.getNotes(),
                loan.getCreatedAt(),
                loan.getUpdatedAt()
        );
    }
}
