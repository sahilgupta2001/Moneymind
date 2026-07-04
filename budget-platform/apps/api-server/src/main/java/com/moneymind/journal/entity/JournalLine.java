package com.moneymind.journal.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/** One line of a journal entry: a debit OR a credit against a ledger account (base currency). */
@Entity
@Table(name = "journal_lines")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JournalLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entry_id", nullable = false)
    private Long entryId;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(nullable = false, precision = 19, scale = 4)
    @Builder.Default
    private BigDecimal debit = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 4)
    @Builder.Default
    private BigDecimal credit = BigDecimal.ZERO;
}
