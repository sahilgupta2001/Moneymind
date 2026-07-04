package com.moneymind.ledger.entity;

/** The five fundamental account types. ASSET/EXPENSE are debit-balance; the rest are credit-balance. */
public enum AccountType {
    ASSET,
    LIABILITY,
    EQUITY,
    INCOME,
    EXPENSE;

    /** True for accounts whose normal balance is a debit (assets, expenses). */
    public boolean isDebitNormal() {
        return this == ASSET || this == EXPENSE;
    }
}
