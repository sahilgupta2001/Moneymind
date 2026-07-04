package com.moneymind.journal.entity;

/** Where a journal entry came from. */
public enum JournalSourceType {
    TRANSACTION,  // auto-posted projection of a Transaction
    MANUAL,       // a manual journal entered by the user/CA
    OPENING       // opening-balance entry
}
