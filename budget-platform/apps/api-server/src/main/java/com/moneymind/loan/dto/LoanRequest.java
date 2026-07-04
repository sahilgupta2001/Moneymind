package com.moneymind.loan.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LoanRequest(
        @NotBlank String borrower,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @NotNull LocalDate lentDate,
        LocalDate dueDate,
        String notes
) {}
