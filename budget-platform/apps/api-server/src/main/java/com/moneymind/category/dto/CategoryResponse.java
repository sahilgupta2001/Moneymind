package com.moneymind.category.dto;

import com.moneymind.category.entity.Category;
import com.moneymind.category.entity.CategoryType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CategoryResponse(
        Long id,
        Long parentId,
        String name,
        CategoryType type,
        String color,
        String icon,
        boolean archived,
        BigDecimal gstRate,
        String hsnSac,
        String deductionSection,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static CategoryResponse from(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getParentId(),
                category.getName(),
                category.getType(),
                category.getColor(),
                category.getIcon(),
                category.isArchived(),
                category.getGstRate(),
                category.getHsnSac(),
                category.getDeductionSection(),
                category.getCreatedAt(),
                category.getUpdatedAt()
        );
    }
}
