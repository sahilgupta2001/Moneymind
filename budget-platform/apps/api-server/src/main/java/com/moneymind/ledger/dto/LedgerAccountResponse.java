package com.moneymind.ledger.dto;

import com.moneymind.ledger.entity.AccountType;
import com.moneymind.ledger.entity.LedgerAccount;

public record LedgerAccountResponse(
        Long id,
        String code,
        String name,
        AccountType accountType,
        String groupName,
        Long walletId,
        Long categoryId,
        boolean system
) {
    public static LedgerAccountResponse from(LedgerAccount a) {
        return new LedgerAccountResponse(
                a.getId(), a.getCode(), a.getName(), a.getAccountType(), a.getGroupName(),
                a.getWalletId(), a.getCategoryId(), a.isSystemFlag());
    }
}
