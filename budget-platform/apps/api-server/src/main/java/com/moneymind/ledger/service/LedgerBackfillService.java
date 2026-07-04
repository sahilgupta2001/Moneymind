package com.moneymind.ledger.service;

import com.moneymind.category.entity.Category;
import com.moneymind.category.repository.CategoryRepository;
import com.moneymind.currency.service.ExchangeRateService;
import com.moneymind.journal.entity.JournalSourceType;
import com.moneymind.journal.repository.JournalEntryRepository;
import com.moneymind.journal.service.JournalPostingService;
import com.moneymind.ledger.entity.LedgerAccount;
import com.moneymind.transaction.entity.Transaction;
import com.moneymind.transaction.repository.TransactionRepository;
import com.moneymind.wallet.entity.Wallet;
import com.moneymind.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * One-time (idempotent) backfill: materialise accounts for existing wallets/categories, post a
 * journal entry for every transaction that doesn't have one yet, and (re)post each wallet's
 * opening balance so the ledger reconciles to the wallet's actual balance. Safe to run repeatedly.
 */
@Service
@RequiredArgsConstructor
public class LedgerBackfillService {

    private final WalletRepository walletRepository;
    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;
    private final ChartOfAccountsService chart;
    private final JournalPostingService posting;
    private final JournalEntryRepository entryRepository;
    private final ExchangeRateService exchangeRateService;

    public record BackfillResult(int accountsEnsured, int transactionsPosted, int openingsPosted) {}

    @Transactional
    public BackfillResult backfill(Long userId) {
        String base = exchangeRateService.baseCurrency(userId);
        List<Wallet> wallets = walletRepository.findByUserIdOrderByCreatedAtAsc(userId);
        List<Category> categories = categoryRepository.findByUserIdOrderByCreatedAtAsc(userId);

        int accounts = 0;
        for (Wallet w : wallets) {
            chart.accountForWallet(userId, w.getId());
            accounts++;
        }
        for (Category c : categories) {
            chart.accountForCategory(userId, c.getId());
            accounts++;
        }

        int posted = 0;
        for (Transaction tx : transactionRepository.findByUserIdOrderByOccurredOnDescIdDesc(userId)) {
            if (entryRepository.findByUserIdAndSourceTypeAndSourceId(
                    userId, JournalSourceType.TRANSACTION, tx.getId()).isEmpty()) {
                posting.postForTransaction(userId, tx);
                posted++;
            }
        }

        int openings = 0;
        for (Wallet w : wallets) {
            LedgerAccount acct = chart.accountForWallet(userId, w.getId());
            BigDecimal desiredBase = w.getCurrency().equals(base)
                    ? w.getBalance()
                    : exchangeRateService.tryConvert(userId, w.getBalance(), w.getCurrency(), base).orElse(w.getBalance());
            desiredBase = desiredBase.setScale(2, RoundingMode.HALF_UP);
            posting.postOpening(userId, w.getId(), acct.getId(), desiredBase, openingDate(w));
            openings++;
        }

        return new BackfillResult(accounts, posted, openings);
    }

    private static LocalDate openingDate(Wallet w) {
        return w.getCreatedAt() != null ? w.getCreatedAt().toLocalDate() : LocalDate.now();
    }
}
