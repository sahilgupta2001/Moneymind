package com.moneymind.paymentimport.entity;

/** Money direction parsed from a payment message: DEBIT → EXPENSE, CREDIT → INCOME. */
public enum PaymentDirection {
    DEBIT,
    CREDIT
}
