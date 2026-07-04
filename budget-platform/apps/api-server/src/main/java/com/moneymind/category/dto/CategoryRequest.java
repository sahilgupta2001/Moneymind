package com.moneymind.category.dto;

import com.moneymind.category.entity.CategoryType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CategoryRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull CategoryType type,
        Long parentId,
        @Size(max = 20) String color,
        @Size(max = 50) String icon,
        // Tax / GST defaults (all optional).
        @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal gstRate,
        @Size(max = 20) String hsnSac,
        @Size(max = 20) String deductionSection
) {}
