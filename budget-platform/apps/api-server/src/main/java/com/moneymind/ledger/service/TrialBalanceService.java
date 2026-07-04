package com.moneymind.ledger.service;

import com.moneymind.currency.service.ExchangeRateService;
import com.moneymind.ledger.dto.LedgerAccountResponse;
import com.moneymind.ledger.dto.TrialBalanceResponse;
import com.moneymind.ledger.entity.LedgerAccount;
import com.moneymind.ledger.repository.LedgerAccountRepository;
import com.moneymind.journal.repository.JournalLineRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TrialBalanceService {

    private final LedgerAccountRepository accountRepository;
    private final JournalLineRepository lineRepository;
    private final ExchangeRateService exchangeRateService;

    @Transactional(readOnly = true)
    public List<LedgerAccountResponse> listAccounts(Long userId) {
        return accountRepository.findByUserIdOrderByAccountTypeAscNameAsc(userId).stream()
                .map(LedgerAccountResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TrialBalanceResponse trialBalance(Long userId, LocalDate asOf) {
        // accountId -> [debitSum, creditSum]
        Map<Long, BigDecimal[]> sums = new HashMap<>();
        for (Object[] row : lineRepository.accountBalances(userId, asOf)) {
            Long accountId = ((Number) row[0]).longValue();
            BigDecimal debit = toBig(row[1]);
            BigDecimal credit = toBig(row[2]);
            sums.put(accountId, new BigDecimal[]{debit, credit});
        }

        Map<Long, LedgerAccount> accounts = new HashMap<>();
        for (LedgerAccount a : accountRepository.findByUserIdOrderByAccountTypeAscNameAsc(userId)) {
            accounts.put(a.getId(), a);
        }

        List<TrialBalanceResponse.Row> rows = new java.util.ArrayList<>();
        BigDecimal totalDebit = BigDecimal.ZERO;
        BigDecimal totalCredit = BigDecimal.ZERO;
        // Stable order: by account type then name.
        for (LedgerAccount a : accountRepository.findByUserIdOrderByAccountTypeAscNameAsc(userId)) {
            BigDecimal[] s = sums.get(a.getId());
            if (s == null) {
                continue; // no activity — omit from the trial balance
            }
            BigDecimal net = s[0].subtract(s[1]); // debit - credit
            BigDecimal debitCol = net.signum() >= 0 ? net : BigDecimal.ZERO;
            BigDecimal creditCol = net.signum() < 0 ? net.negate() : BigDecimal.ZERO;
            rows.add(new TrialBalanceResponse.Row(a.getId(), a.getName(), a.getAccountType(), debitCol, creditCol));
            totalDebit = totalDebit.add(debitCol);
            totalCredit = totalCredit.add(creditCol);
        }

        boolean balanced = totalDebit.compareTo(totalCredit) == 0;
        return new TrialBalanceResponse(
                asOf, exchangeRateService.baseCurrency(userId), rows, totalDebit, totalCredit, balanced);
    }

    private static BigDecimal toBig(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return value instanceof BigDecimal bd ? bd : new BigDecimal(value.toString());
    }
}
