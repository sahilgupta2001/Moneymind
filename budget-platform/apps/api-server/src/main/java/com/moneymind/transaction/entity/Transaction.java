package com.moneymind.transaction.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "wallet_id", nullable = false)
    private Long walletId;

    @Column(name = "to_wallet_id")
    private Long toWalletId;

    @Column(name = "category_id")
    private Long categoryId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    /** For cross-currency transfers: the credited amount in the destination wallet's currency. */
    @Column(name = "to_amount", precision = 19, scale = 4)
    private BigDecimal toAmount;

    private String description;

    /** GST rate (%) applied to this transaction, e.g. 18.00. Null = not GST-tagged. */
    @Column(name = "gst_rate", precision = 5, scale = 2)
    private BigDecimal gstRate;

    /** HSN (goods) / SAC (services) code. */
    @Column(name = "hsn_sac", length = 20)
    private String hsnSac;

    /** Income-Tax deduction section claimed, e.g. "80C". */
    @Column(name = "deduction_section", length = 20)
    private String deductionSection;

    /** True when this is a business expense/income (vs personal) — drives tax treatment. */
    @Column(name = "business_expense", nullable = false)
    @Builder.Default
    private boolean businessExpense = false;

    /** TDS deducted on this transaction (credit on income, deposited on expense). Null = none. */
    @Column(name = "tds_amount", precision = 19, scale = 4)
    private BigDecimal tdsAmount;

    /** True once matched against a bank statement (bank reconciliation). */
    @Column(nullable = false)
    @Builder.Default
    private boolean reconciled = false;

    @Column(name = "occurred_on", nullable = false)
    private LocalDate occurredOn;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void prePersist() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
