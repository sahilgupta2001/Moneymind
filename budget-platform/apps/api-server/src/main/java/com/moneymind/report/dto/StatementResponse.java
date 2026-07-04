package com.moneymind.report.dto;

import com.moneymind.transaction.dto.TransactionResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record StatementResponse(
        LocalDate from,
        LocalDate to,
        String baseCurrency,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal net,
        int transactionCount,
        List<CategoryAmount> incomeByCategory,
        List<CategoryAmount> expenseByCategory,
        List<WalletActivity> byWallet,
        List<TransactionResponse> transactions
) {}
