package com.moneymind.ledger.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.category.entity.Category;
import com.moneymind.category.entity.CategoryType;
import com.moneymind.category.repository.CategoryRepository;
import com.moneymind.ledger.entity.AccountType;
import com.moneymind.ledger.entity.LedgerAccount;
import com.moneymind.ledger.repository.LedgerAccountRepository;
import com.moneymind.wallet.entity.Wallet;
import com.moneymind.wallet.entity.WalletType;
import com.moneymind.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Owns the chart of accounts. Accounts are created lazily: the ledger account for a wallet or
 * category is materialised the first time it's needed (during posting), and system accounts
 * (forex, uncategorised, opening-balance equity) are looked up by a stable code.
 */
@Service
@RequiredArgsConstructor
public class ChartOfAccountsService {

    public static final String CODE_FOREX = "SYS_FOREX";
    public static final String CODE_UNCAT_INCOME = "SYS_UNCAT_INCOME";
    public static final String CODE_UNCAT_EXPENSE = "SYS_UNCAT_EXPENSE";
    public static final String CODE_OPENING_EQUITY = "SYS_OPENING_EQUITY";

    private final LedgerAccountRepository accountRepository;
    private final WalletRepository walletRepository;
    private final CategoryRepository categoryRepository;

    @Transactional
    public LedgerAccount accountForWallet(Long userId, Long walletId) {
        return accountRepository.findByUserIdAndWalletId(userId, walletId).orElseGet(() -> {
            Wallet w = walletRepository.findByIdAndUserId(walletId, userId)
                    .orElseThrow(() -> new BusinessException("Wallet not found", HttpStatus.BAD_REQUEST));
            boolean card = w.getType() == WalletType.CARD;
            return accountRepository.save(LedgerAccount.builder()
                    .userId(userId)
                    .name(w.getName())
                    .accountType(card ? AccountType.LIABILITY : AccountType.ASSET)
                    .groupName(walletGroup(w.getType()))
                    .walletId(walletId)
                    .build());
        });
    }

    @Transactional
    public LedgerAccount accountForCategory(Long userId, Long categoryId) {
        return accountRepository.findByUserIdAndCategoryId(userId, categoryId).orElseGet(() -> {
            Category c = categoryRepository.findByIdAndUserId(categoryId, userId)
                    .orElseThrow(() -> new BusinessException("Category not found", HttpStatus.BAD_REQUEST));
            boolean income = c.getType() == CategoryType.INCOME;
            return accountRepository.save(LedgerAccount.builder()
                    .userId(userId)
                    .name(c.getName())
                    .accountType(income ? AccountType.INCOME : AccountType.EXPENSE)
                    .groupName(income ? "Income" : "Expenses")
                    .categoryId(categoryId)
                    .build());
        });
    }

    @Transactional
    public LedgerAccount uncategorized(Long userId, boolean income) {
        return income
                ? systemAccount(userId, CODE_UNCAT_INCOME, "Uncategorized Income", AccountType.INCOME, "Income")
                : systemAccount(userId, CODE_UNCAT_EXPENSE, "Uncategorized Expense", AccountType.EXPENSE, "Expenses");
    }

    @Transactional
    public LedgerAccount forex(Long userId) {
        return systemAccount(userId, CODE_FOREX, "Forex Gain/Loss", AccountType.INCOME, "Other Income");
    }

    @Transactional
    public LedgerAccount openingEquity(Long userId) {
        return systemAccount(userId, CODE_OPENING_EQUITY, "Opening Balance Equity", AccountType.EQUITY, "Equity");
    }

    /** Create a user-defined ledger account (e.g. Depreciation) for use in manual journals. */
    @Transactional
    public LedgerAccount createManual(Long userId, String name, AccountType type, String group) {
        return accountRepository.save(LedgerAccount.builder()
                .userId(userId).name(name).accountType(type).groupName(group).systemFlag(false).build());
    }

    @Transactional
    public LedgerAccount systemAccount(Long userId, String code, String name, AccountType type, String group) {
        return accountRepository.findByUserIdAndCode(userId, code).orElseGet(() ->
                accountRepository.save(LedgerAccount.builder()
                        .userId(userId).code(code).name(name).accountType(type).groupName(group)
                        .systemFlag(true).build()));
    }

    private static String walletGroup(WalletType type) {
        return switch (type) {
            case CARD -> "Credit Cards";
            case CASH -> "Cash";
            case BANK, SAVINGS -> "Bank Accounts";
            case INVESTMENT -> "Investments";
            case OTHER -> "Other Assets";
        };
    }
}
