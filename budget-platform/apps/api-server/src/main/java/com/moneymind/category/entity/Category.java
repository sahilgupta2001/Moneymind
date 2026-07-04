package com.moneymind.category.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "categories")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "parent_id")
    private Long parentId;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CategoryType type;

    private String color;

    private String icon;

    /** Default GST rate (%) for transactions in this category, e.g. 18.00. Null = not GST-tagged. */
    @Column(name = "gst_rate", precision = 5, scale = 2)
    private BigDecimal gstRate;

    /** Default HSN (goods) / SAC (services) code. */
    @Column(name = "hsn_sac", length = 20)
    private String hsnSac;

    /** Default Income-Tax deduction section, e.g. "80C", "80D". */
    @Column(name = "deduction_section", length = 20)
    private String deductionSection;

    @Column(nullable = false)
    @Builder.Default
    private boolean archived = false;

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
