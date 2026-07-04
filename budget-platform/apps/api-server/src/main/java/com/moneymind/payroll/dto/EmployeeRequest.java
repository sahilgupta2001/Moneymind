package com.moneymind.payroll.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record EmployeeRequest(
        @NotBlank @Size(max = 150) String name,
        @PositiveOrZero BigDecimal basicSalary,
        @PositiveOrZero BigDecimal hra,
        @PositiveOrZero BigDecimal allowances,
        @PositiveOrZero BigDecimal monthlyTds
) {}
