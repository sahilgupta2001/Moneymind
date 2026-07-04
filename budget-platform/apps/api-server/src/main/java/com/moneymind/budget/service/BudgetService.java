package com.moneymind.budget.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.budget.dto.BudgetRequest;
import com.moneymind.budget.dto.BudgetResponse;
import com.moneymind.budget.entity.Budget;
import com.moneymind.budget.entity.BudgetPeriod;
import com.moneymind.budget.repository.BudgetRepository;
import com.moneymind.category.entity.Category;
import com.moneymind.category.entity.CategoryType;
import com.moneymind.category.repository.CategoryRepository;
import com.moneymind.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;

    @Transactional(readOnly = true)
    public List<BudgetResponse> list(Long userId) {
        return budgetRepository.findByUserIdOrderByCreatedAtAsc(userId).stream()
                .map(b -> toResponse(userId, b))
                .toList();
    }

    @Transactional(readOnly = true)
    public BudgetResponse get(Long userId, Long id) {
        return toResponse(userId, findOwned(userId, id));
    }

    @Transactional
    public BudgetResponse create(Long userId, BudgetRequest request) {
        validateCategory(userId, request.categoryId());
        if (budgetRepository.existsByUserIdAndCategoryId(userId, request.categoryId())) {
            throw new BusinessException("A budget already exists for this category", HttpStatus.CONFLICT);
        }
        Budget budget = Budget.builder()
                .userId(userId)
                .categoryId(request.categoryId())
                .amount(request.amount())
                .period(request.period())
                .build();
        return toResponse(userId, budgetRepository.save(budget));
    }

    @Transactional
    public BudgetResponse update(Long userId, Long id, BudgetRequest request) {
        Budget budget = findOwned(userId, id);
        validateCategory(userId, request.categoryId());
        if (budgetRepository.existsByUserIdAndCategoryIdAndIdNot(userId, request.categoryId(), id)) {
            throw new BusinessException("A budget already exists for this category", HttpStatus.CONFLICT);
        }
        budget.setCategoryId(request.categoryId());
        budget.setAmount(request.amount());
        budget.setPeriod(request.period());
        return toResponse(userId, budgetRepository.save(budget));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        budgetRepository.delete(findOwned(userId, id));
    }

    private void validateCategory(Long userId, Long categoryId) {
        Category category = categoryRepository.findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> new BusinessException("Category not found", HttpStatus.BAD_REQUEST));
        if (category.getType() != CategoryType.EXPENSE) {
            throw new BusinessException("Budgets can only be set on expense categories", HttpStatus.BAD_REQUEST);
        }
    }

    private Budget findOwned(Long userId, Long id) {
        return budgetRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget", id));
    }

    private BudgetResponse toResponse(Long userId, Budget budget) {
        LocalDate[] bounds = periodBounds(budget.getPeriod(), LocalDate.now());

        List<com.moneymind.category.entity.Category> children =
                categoryRepository.findByParentIdAndUserId(budget.getCategoryId(), userId);
        BigDecimal spent;
        if (children.isEmpty()) {
            spent = transactionRepository.sumExpenses(userId, budget.getCategoryId(), bounds[0], bounds[1]);
        } else {
            List<Long> ids = new ArrayList<>();
            ids.add(budget.getCategoryId());
            children.forEach(c -> ids.add(c.getId()));
            spent = transactionRepository.sumExpensesInCategories(userId, ids, bounds[0], bounds[1]);
        }
        if (spent == null) {
            spent = BigDecimal.ZERO;
        }
        String categoryName = categoryRepository.findByIdAndUserId(budget.getCategoryId(), userId)
                .map(Category::getName)
                .orElse(null);
        return new BudgetResponse(
                budget.getId(),
                budget.getCategoryId(),
                categoryName,
                budget.getPeriod(),
                budget.getAmount(),
                spent,
                budget.getAmount().subtract(spent),
                bounds[0],
                bounds[1]
        );
    }

    /** Returns [start, end] (inclusive) of the current period containing {@code today}. */
    private LocalDate[] periodBounds(BudgetPeriod period, LocalDate today) {
        return switch (period) {
            case WEEKLY -> {
                LocalDate start = today.with(DayOfWeek.MONDAY);
                yield new LocalDate[]{start, start.plusDays(6)};
            }
            case MONTHLY -> {
                LocalDate start = today.withDayOfMonth(1);
                yield new LocalDate[]{start, today.withDayOfMonth(today.lengthOfMonth())};
            }
            case YEARLY -> {
                LocalDate start = today.withDayOfYear(1);
                yield new LocalDate[]{start, today.withDayOfYear(today.lengthOfYear())};
            }
        };
    }
}
