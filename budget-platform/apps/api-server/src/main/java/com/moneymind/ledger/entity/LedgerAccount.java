package com.moneymind.ledger.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** An account in the chart of accounts. Mapped to a wallet or category, or a system account. */
@Entity
@Table(name = "ledger_accounts")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LedgerAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** Stable key for system accounts (e.g. "SYS_FOREX"); null for wallet/category accounts. */
    @Column(length = 40)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_type", nullable = false, length = 12)
    private AccountType accountType;

    @Column(name = "group_name", length = 60)
    private String groupName;

    @Column(name = "wallet_id")
    private Long walletId;

    @Column(name = "category_id")
    private Long categoryId;

    @Column(name = "system_flag", nullable = false)
    @Builder.Default
    private boolean systemFlag = false;

    @Column(nullable = false)
    @Builder.Default
    private boolean archived = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        createdAt = LocalDateTime.now();
    }
}
