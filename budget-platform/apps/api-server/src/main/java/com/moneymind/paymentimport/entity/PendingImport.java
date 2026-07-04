package com.moneymind.paymentimport.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** A payment message staged for review before it becomes a real transaction. */
@Entity
@Table(name = "pending_imports")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PendingImport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "raw_text", nullable = false, length = 2000)
    private String rawText;

    @Column(precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private PaymentDirection direction;

    @Column(length = 255)
    private String merchant;

    @Column(name = "occurred_on")
    private LocalDate occurredOn;

    @Column(name = "suggested_wallet_id")
    private Long suggestedWalletId;

    @Column(name = "suggested_category_id")
    private Long suggestedCategoryId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    @Builder.Default
    private ImportStatus status = ImportStatus.PENDING;

    @Column(name = "dedupe_key", nullable = false, length = 64)
    private String dedupeKey;

    @Column(nullable = false)
    @Builder.Default
    private double confidence = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private ImportSource source = ImportSource.PASTE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        createdAt = LocalDateTime.now();
    }
}
