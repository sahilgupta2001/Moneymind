package com.moneymind.payroll.dto;

import java.math.BigDecimal;
import java.util.List;

public record PayrollRegisterResponse(
        List<PayslipResponse> payslips,
        BigDecimal totalGross,
        BigDecimal totalDeductions,
        BigDecimal totalNet,
        BigDecimal totalCtc
) {}
