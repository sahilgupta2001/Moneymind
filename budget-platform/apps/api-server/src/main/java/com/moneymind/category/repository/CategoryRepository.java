package com.moneymind.category.repository;

import com.moneymind.category.entity.Category;
import com.moneymind.category.entity.CategoryType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findByUserIdOrderByCreatedAtAsc(Long userId);
    Optional<Category> findByIdAndUserId(Long id, Long userId);
    boolean existsByUserIdAndTypeAndNameIgnoreCaseAndIdNot(Long userId, CategoryType type, String name, Long id);
    boolean existsByUserIdAndTypeAndNameIgnoreCase(Long userId, CategoryType type, String name);
    boolean existsByParentId(Long parentId);
    List<Category> findByParentIdAndUserId(Long parentId, Long userId);
}
