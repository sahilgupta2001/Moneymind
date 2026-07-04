package com.moneymind.journal.service;

import com.moneymind.currency.service.ExchangeRateService;
import com.moneymind.journal.entity.JournalEntry;
import com.moneymind.journal.entity.JournalLine;
import com.moneymind.journal.entity.JournalSourceType;
import com.moneymind.journal.repository.JournalEntryRepository;
import com.moneymind.journal.repository.JournalLineRepository;
import com.moneymind.ledger.entity.LedgerAccount;
import com.moneymind.ledger.service.ChartOfAccountsService;
import com.moneymind.transaction.entity.Transaction;
import com.moneymind.transaction.entity.TransactionType;
import com.moneymind.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Posts each {@link Transaction} as a balanced double-entry projection (Σdebit = Σcredit), in the
 * user's base currency. Re-posting (on update) deletes the prior entry first; deletion removes it.
 * This is a derived ledger — transactions remain the source of truth.
 */
@Service
@RequiredArgsConstructor
public class JournalPostingService {

    private final ChartOfAccountsService chart;
    private final JournalEntryRepository entryRepository;
    private final JournalLineRepository lineRepository;
    private final ExchangeRateService exchangeRateService;
    private final WalletRepository walletRepository;

    /** A debit or credit against an account, pre-persistence. */
    private record PendingLine(Long accountId, BigDecimal debit, BigDecimal credit) {}

    @Transactional
    public void postForTransaction(Long userId, Transaction tx) {
        reverseForTransaction(userId, tx.getId()); // idempotent re-post
        String base = exchangeRateService.baseCurrency(userId);
        List<PendingLine> lines = new ArrayList<>();

        switch (tx.getType()) {
            case INCOME -> {
                BigDecimal amt = toBase(userId, base, tx.getWalletId(), tx.getAmount());
                LedgerAccount wallet = chart.accountForWallet(userId, tx.getWalletId());
                LedgerAccount income = tx.getCategoryId() != null
                        ? chart.accountForCategory(userId, tx.getCategoryId())
                        : chart.uncategorized(userId, true);
                lines.add(debit(wallet.getId(), amt));
                lines.add(credit(income.getId(), amt));
            }
            case EXPENSE -> {
                BigDecimal amt = toBase(userId, base, tx.getWalletId(), tx.getAmount());
                LedgerAccount wallet = chart.accountForWallet(userId, tx.getWalletId());
                LedgerAccount expense = tx.getCategoryId() != null
                        ? chart.accountForCategory(userId, tx.getCategoryId())
                        : chart.uncategorized(userId, false);
                lines.add(debit(expense.getId(), amt));
                lines.add(credit(wallet.getId(), amt));
            }
            case TRANSFER -> {
                BigDecimal srcBase = toBase(userId, base, tx.getWalletId(), tx.getAmount());
                BigDecimal destNative = tx.getToAmount() != null ? tx.getToAmount() : tx.getAmount();
                BigDecimal destBase = toBase(userId, base, tx.getToWalletId(), destNative);
                LedgerAccount src = chart.accountForWallet(userId, tx.getWalletId());
                LedgerAccount dest = chart.accountForWallet(userId, tx.getToWalletId());
                lines.add(debit(dest.getId(), destBase));
                lines.add(credit(src.getId(), srcBase));
                BigDecimal diff = srcBase.subtract(destBase); // src out vs dest in (base)
                if (diff.signum() > 0) {
                    lines.add(debit(chart.forex(userId).getId(), diff));   // forex loss
                } else if (diff.signum() < 0) {
                    lines.add(credit(chart.forex(userId).getId(), diff.negate())); // forex gain
                }
            }
        }

        String narration = tx.getDescription() != null ? tx.getDescription() : tx.getType().name();
        persistEntry(userId, tx.getOccurredOn(), narration, JournalSourceType.TRANSACTION, tx.getId(), lines);
    }

    @Transactional
    public void reverseForTransaction(Long userId, Long transactionId) {
        deleteEntries(userId, JournalSourceType.TRANSACTION, transactionId);
    }

    /**
     * (Re)post a wallet's opening balance so the ledger account nets to {@code desiredBase} (the
     * wallet's current balance in base currency). Idempotent — removes any prior opening first,
     * then sets opening = desiredBase − (transaction net already posted to the account).
     */
    @Transactional
    public void postOpening(Long userId, Long walletId, Long walletAccountId, BigDecimal desiredBase, LocalDate date) {
        deleteEntries(userId, JournalSourceType.OPENING, walletId);
        BigDecimal txnNet = lineRepository.netForAccount(walletAccountId);
        if (txnNet == null) {
            txnNet = BigDecimal.ZERO;
        }
        BigDecimal openingBase = desiredBase.subtract(txnNet);
        if (openingBase.signum() == 0) {
            return;
        }
        LedgerAccount equity = chart.openingEquity(userId);
        List<PendingLine> lines = new ArrayList<>();
        if (openingBase.signum() > 0) {
            lines.add(debit(walletAccountId, openingBase));
            lines.add(credit(equity.getId(), openingBase));
        } else {
            BigDecimal abs = openingBase.negate();
            lines.add(credit(walletAccountId, abs));
            lines.add(debit(equity.getId(), abs));
        }
        persistEntry(userId, date, "Opening balance", JournalSourceType.OPENING, walletId, lines);
    }

    private void deleteEntries(Long userId, JournalSourceType sourceType, Long sourceId) {
        for (JournalEntry e : entryRepository.findByUserIdAndSourceTypeAndSourceId(userId, sourceType, sourceId)) {
            lineRepository.deleteByEntryId(e.getId());
            entryRepository.delete(e);
        }
    }

    private void persistEntry(Long userId, LocalDate date, String narration,
                              JournalSourceType sourceType, Long sourceId, List<PendingLine> lines) {
        // Safety net: never persist an unbalanced entry.
        BigDecimal dr = lines.stream().map(PendingLine::debit).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cr = lines.stream().map(PendingLine::credit).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (dr.compareTo(cr) != 0) {
            throw new IllegalStateException("Refusing to post unbalanced entry: dr=" + dr + " cr=" + cr);
        }
        JournalEntry entry = entryRepository.save(JournalEntry.builder()
                .userId(userId).entryDate(date).narration(narration)
                .sourceType(sourceType).sourceId(sourceId).build());
        for (PendingLine l : lines) {
            lineRepository.save(JournalLine.builder()
                    .entryId(entry.getId()).accountId(l.accountId()).debit(l.debit()).credit(l.credit()).build());
        }
    }

    private BigDecimal toBase(Long userId, String base, Long walletId, BigDecimal amount) {
        String ccy = walletRepository.findByIdAndUserId(walletId, userId)
                .map(w -> w.getCurrency()).orElse(base);
        BigDecimal converted = ccy.equals(base) ? amount
                : exchangeRateService.tryConvert(userId, amount, ccy, base).orElse(amount);
        return converted.setScale(2, RoundingMode.HALF_UP);
    }

    private static PendingLine debit(Long accountId, BigDecimal amount) {
        return new PendingLine(accountId, amount, BigDecimal.ZERO);
    }

    private static PendingLine credit(Long accountId, BigDecimal amount) {
        return new PendingLine(accountId, BigDecimal.ZERO, amount);
    }
}
