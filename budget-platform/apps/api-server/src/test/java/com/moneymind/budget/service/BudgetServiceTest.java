package com.moneymind.budget.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.budget.dto.BudgetRequest;
import com.moneymind.budget.dto.BudgetResponse;
import com.moneymind.budget.entity.Budget;
import com.moneymind.budget.entity.BudgetPeriod;
import com.moneymind.budget.repository.BudgetRepository;
import com.moneymind.category.entity.Category;
import com.moneymind.category.entity.CategoryType;
import com.moneymind.category.repository.CategoryRepository;
import com.moneymind.transaction.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Unit tests for budget creation rules and the live spent/remaining computation. "Spent" is
 * summed from EXPENSE transactions in the budget's category (plus child categories when the
 * category is a parent); remaining = amount − spent, with a null sum treated as zero.
 */
@ExtendWith(MockitoExtension.class)
class BudgetServiceTest {

    private static final long USER = 11L;
    private static final long CAT = 5L;

    @Mock private BudgetRepository budgetRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private TransactionRepository transactionRepository;
    @InjectMocks private BudgetService service;

    private Category expenseCategory() {
        return Category.builder().id(CAT).userId(USER).name("Food").type(CategoryType.EXPENSE).build();
    }

    private BudgetRequest request() {
        return new BudgetRequest(CAT, new BigDecimal("200.00"), BudgetPeriod.MONTHLY);
    }

    private static void assertAmount(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "expected " + expected + " but was " + actual);
    }

    private void stubCreateChain() {
        when(categoryRepository.findByIdAndUserId(CAT, USER)).thenReturn(Optional.of(expenseCategory()));
        when(budgetRepository.existsByUserIdAndCategoryId(USER, CAT)).thenReturn(false);
        when(budgetRepository.save(any(Budget.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void createRejectsNonExpenseCategory() {
        Category income = Category.builder().id(CAT).userId(USER).name("Salary").type(CategoryType.INCOME).build();
        when(categoryRepository.findByIdAndUserId(CAT, USER)).thenReturn(Optional.of(income));
        assertThrows(BusinessException.class, () -> service.create(USER, request()));
    }

    @Test
    void createRejectsDuplicateBudgetForCategory() {
        when(categoryRepository.findByIdAndUserId(CAT, USER)).thenReturn(Optional.of(expenseCategory()));
        when(budgetRepository.existsByUserIdAndCategoryId(USER, CAT)).thenReturn(true);
        assertThrows(BusinessException.class, () -> service.create(USER, request()));
    }

    @Test
    void spentAndRemainingComputedFromCategoryExpenses() {
        stubCreateChain();
        when(categoryRepository.findByParentIdAndUserId(CAT, USER)).thenReturn(List.of()); // leaf category
        when(transactionRepository.sumExpenses(eq(USER), eq(CAT), any(), any()))
                .thenReturn(new BigDecimal("30.00"));

        BudgetResponse res = service.create(USER, request());

        assertAmount("200.00", res.amount());
        assertAmount("30.00", res.spent());
        assertAmount("170.00", res.remaining());
        assertEquals("Food", res.categoryName());
    }

    @Test
    void spentSumsChildCategoriesWhenCategoryIsAParent() {
        stubCreateChain();
        Category child = Category.builder().id(6L).userId(USER).parentId(CAT)
                .name("Groceries").type(CategoryType.EXPENSE).build();
        when(categoryRepository.findByParentIdAndUserId(CAT, USER)).thenReturn(List.of(child));
        when(transactionRepository.sumExpensesInCategories(eq(USER), anyCollection(), any(), any()))
                .thenReturn(new BigDecimal("50.00"));

        BudgetResponse res = service.create(USER, request());

        assertAmount("50.00", res.spent());     // parent + child expenses
        assertAmount("150.00", res.remaining());
    }

    @Test
    void nullExpenseSumIsTreatedAsZeroSpent() {
        stubCreateChain();
        when(categoryRepository.findByParentIdAndUserId(CAT, USER)).thenReturn(List.of());
        when(transactionRepository.sumExpenses(eq(USER), eq(CAT), any(), any())).thenReturn(null);

        BudgetResponse res = service.create(USER, request());

        assertAmount("0", res.spent());
        assertAmount("200.00", res.remaining());
    }
}
