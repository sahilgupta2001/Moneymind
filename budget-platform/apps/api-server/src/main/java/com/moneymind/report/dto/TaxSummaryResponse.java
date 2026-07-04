package com.moneymind.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Tax-time summary in the user's base currency: Income-Tax deductions claimed (by section) and a
 * GST input/output position. GST components are derived treating tagged amounts as GST-inclusive.
 */
public record TaxSummaryResponse(
        LocalDate from,
        LocalDate to,
        String baseCurrency,
        List<DeductionAmount> deductions,
        BigDecimal totalDeductions,
        BigDecimal gstInput,    // GST embedded in business expenses (input tax credit)
        BigDecimal gstOutput,   // GST embedded in income (output tax)
        BigDecimal netGst,      // output - input (positive = payable)
        BigDecimal businessIncome,
        BigDecimal businessExpense,
        BigDecimal businessNet,
        BigDecimal tdsCredit,    // TDS deducted on income — claimable credit (26AS)
        BigDecimal tdsDeducted   // TDS you deducted on expenses — to be deposited
) {
    public record DeductionAmount(String section, BigDecimal total) {}
}
