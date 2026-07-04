package com.moneymind.ledger.service;

import com.moneymind.currency.service.ExchangeRateService;
import com.moneymind.journal.repository.JournalLineRepository;
import com.moneymind.ledger.dto.BalanceSheetResponse;
import com.moneymind.ledger.dto.ProfitLossResponse;
import com.moneymind.ledger.entity.AccountType;
import com.moneymind.ledger.entity.LedgerAccount;
import com.moneymind.ledger.repository.LedgerAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Builds sign-off-grade financial statements (P&L, Balance Sheet) from the double-entry ledger. */
@Service
@RequiredArgsConstructor
public class FinancialStatementsService {

    private final LedgerAccountRepository accountRepository;
    private final JournalLineRepository lineRepository;
    private final ExchangeRateService exchangeRateService;

    @Transactional(readOnly = true)
    public ProfitLossResponse profitLoss(Long userId, LocalDate from, LocalDate to) {
        Map<Long, BigDecimal[]> sums = sums(lineRepository.accountBalancesBetween(userId, from, to));
        Map<Long, LedgerAccount> accounts = accountsById(userId);

        List<ProfitLossResponse.LineItem> income = new ArrayList<>();
        List<ProfitLossResponse.LineItem> expenses = new ArrayList<>();
        BigDecimal totalIncome = BigDecimal.ZERO;
        BigDecimal totalExpense = BigDecimal.ZERO;

        for (LedgerAccount a : accountRepository.findByUserIdOrderByAccountTypeAscNameAsc(userId)) {
            BigDecimal[] s = sums.get(a.getId());
            if (s == null) continue;
            BigDecimal net = s[0].subtract(s[1]); // debit - credit
            if (a.getAccountType() == AccountType.INCOME) {
                BigDecimal amt = net.negate(); // credit-positive
                if (amt.signum() != 0) { income.add(new ProfitLossResponse.LineItem(a.getName(), amt)); totalIncome = totalIncome.add(amt); }
            } else if (a.getAccountType() == AccountType.EXPENSE) {
                if (net.signum() != 0) { expenses.add(new ProfitLossResponse.LineItem(a.getName(), net)); totalExpense = totalExpense.add(net); }
            }
        }
        return new ProfitLossResponse(from, to, exchangeRateService.baseCurrency(userId),
                income, totalIncome, expenses, totalExpense, totalIncome.subtract(totalExpense));
    }

    @Transactional(readOnly = true)
    public BalanceSheetResponse balanceSheet(Long userId, LocalDate asOf) {
        Map<Long, BigDecimal[]> sums = sums(lineRepository.accountBalances(userId, asOf));

        List<BalanceSheetResponse.LineItem> assets = new ArrayList<>();
        List<BalanceSheetResponse.LineItem> liabilities = new ArrayList<>();
        List<BalanceSheetResponse.LineItem> equity = new ArrayList<>();
        BigDecimal totalAssets = BigDecimal.ZERO, totalLiab = BigDecimal.ZERO, totalEquity = BigDecimal.ZERO;
        BigDecimal income = BigDecimal.ZERO, expense = BigDecimal.ZERO;

        for (LedgerAccount a : accountRepository.findByUserIdOrderByAccountTypeAscNameAsc(userId)) {
            BigDecimal[] s = sums.get(a.getId());
            if (s == null) continue;
            BigDecimal net = s[0].subtract(s[1]); // debit - credit
            switch (a.getAccountType()) {
                case ASSET -> { if (net.signum() != 0) { assets.add(item(a.getName(), net)); totalAssets = totalAssets.add(net); } }
                case LIABILITY -> { BigDecimal v = net.negate(); if (v.signum() != 0) { liabilities.add(item(a.getName(), v)); totalLiab = totalLiab.add(v); } }
                case EQUITY -> { BigDecimal v = net.negate(); if (v.signum() != 0) { equity.add(item(a.getName(), v)); totalEquity = totalEquity.add(v); } }
                case INCOME -> income = income.add(net.negate());
                case EXPENSE -> expense = expense.add(net);
            }
        }
        BigDecimal retained = income.subtract(expense); // net profit to date → retained earnings
        BigDecimal totalLE = totalLiab.add(totalEquity).add(retained);
        boolean balanced = totalAssets.compareTo(totalLE) == 0;
        return new BalanceSheetResponse(asOf, exchangeRateService.baseCurrency(userId),
                assets, totalAssets, liabilities, totalLiab, equity, totalEquity, retained, totalLE, balanced);
    }

    private static BalanceSheetResponse.LineItem item(String name, BigDecimal amount) {
        return new BalanceSheetResponse.LineItem(name, amount);
    }

    private Map<Long, LedgerAccount> accountsById(Long userId) {
        Map<Long, LedgerAccount> map = new HashMap<>();
        accountRepository.findByUserIdOrderByAccountTypeAscNameAsc(userId).forEach(a -> map.put(a.getId(), a));
        return map;
    }

    private static Map<Long, BigDecimal[]> sums(List<Object[]> rows) {
        Map<Long, BigDecimal[]> map = new HashMap<>();
        for (Object[] r : rows) {
            map.put(((Number) r[0]).longValue(), new BigDecimal[]{toBig(r[1]), toBig(r[2])});
        }
        return map;
    }

    private static BigDecimal toBig(Object v) {
        return v == null ? BigDecimal.ZERO : (v instanceof BigDecimal bd ? bd : new BigDecimal(v.toString()));
    }
}
