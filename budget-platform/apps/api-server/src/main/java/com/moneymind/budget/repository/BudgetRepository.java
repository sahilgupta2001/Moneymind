package com.moneymind.budget.repository;

import com.moneymind.budget.entity.Budget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
    List<Budget> findByUserIdOrderByCreatedAtAsc(Long userId);
    Optional<Budget> findByIdAndUserId(Long id, Long userId);
    boolean existsByUserIdAndCategoryId(Long userId, Long categoryId);
    boolean existsByUserIdAndCategoryIdAndIdNot(Long userId, Long categoryId, Long id);
}
