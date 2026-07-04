package com.moneymind.payroll.dto;

import java.math.BigDecimal;

/** One employee's monthly payslip computation (Indian statutory deductions). */
public record PayslipResponse(
        Long employeeId,
        String name,
        BigDecimal basic,
        BigDecimal hra,
        BigDecimal allowances,
        BigDecimal gross,
        BigDecimal pf,                // employee PF (12% of basic, capped)
        BigDecimal esi,               // employee ESI (0.75% of gross if ≤ 21k)
        BigDecimal professionalTax,
        BigDecimal tds,
        BigDecimal totalDeductions,
        BigDecimal netPay,
        BigDecimal employerPf,
        BigDecimal employerEsi,
        BigDecimal ctc
) {}
