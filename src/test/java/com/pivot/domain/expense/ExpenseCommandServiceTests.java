package com.pivot.domain.expense;

import com.pivot.domain.budget.calculator.ExpenseBudgetCalculator;
import com.pivot.domain.budget.repository.MonthlyBudgetRepository;
import com.pivot.domain.category.entity.Category;
import com.pivot.domain.category.repository.CategoryRepository;
import com.pivot.domain.expense.dto.CreateExpenseRequest;
import com.pivot.domain.expense.entity.Expense;
import com.pivot.domain.expense.exception.ExpenseErrorCode;
import com.pivot.domain.expense.repository.ExpenseRepository;
import com.pivot.domain.expense.service.ExpenseCommandService;
import com.pivot.domain.paymentmethod.repository.PaymentMethodRepository;
import com.pivot.global.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExpenseCommandServiceTests {
    private static final Instant NOW = Instant.parse("2026-12-30T09:00:00Z");

    private final ExpenseRepository expenses = mock(ExpenseRepository.class);
    private final CategoryRepository categories = mock(CategoryRepository.class);
    private final PaymentMethodRepository paymentMethods = mock(PaymentMethodRepository.class);
    private final MonthlyBudgetRepository budgets = mock(MonthlyBudgetRepository.class);
    private final ExpenseCommandService service = new ExpenseCommandService(expenses, categories, paymentMethods,
            budgets, new ExpenseBudgetCalculator(), Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void rejectsFutureExpenseTimeBeforeLoadingReferences() {
        var request = new CreateExpenseRequest(2_000, NOW.plusSeconds(1), 4L,
                Expense.ExpenseType.DAILY, null, null);

        var exception = assertThrows(BusinessException.class, () -> service.createExpense(7L, request));

        assertEquals(ExpenseErrorCode.FUTURE_EXPENSE_NOT_ALLOWED, exception.getErrorCode());
        verify(categories, never()).findAvailableById(any(), any());
        verify(expenses, never()).save(any());
    }

    @Test
    void savesCurrentMonthExpenseWithCategorySnapshotWhenBudgetIsMissing() {
        var category = mock(Category.class);
        when(category.getParentCategoryId()).thenReturn(1L);
        when(category.getId()).thenReturn(4L);
        when(category.getName()).thenReturn("카페·음료");
        when(categories.findAvailableById(4L, 7L)).thenReturn(Optional.of(category));
        when(expenses.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(budgets.findByMemberIdAndYearMonth(7L, "2026-12")).thenReturn(Optional.empty());

        var request = new CreateExpenseRequest(4_500, NOW, 4L, null, null, "점심 후 커피");
        var result = service.createExpense(7L, request);

        assertEquals("카페·음료", result.categoryName());
        assertEquals("DAILY", result.expenseType());
        assertEquals("점심 후 커피", result.memo());
        assertEquals(null, result.dailyAvailableAmount());
        verify(expenses).save(any(Expense.class));
    }

    @Test
    void rejectsExpenseWhenCategoryDoesNotBelongToMemberOrDefaultSet() {
        when(categories.findAvailableById(4L, 7L)).thenReturn(Optional.empty());
        var request = new CreateExpenseRequest(4_500, NOW, 4L, Expense.ExpenseType.DAILY, null, null);

        var exception = assertThrows(BusinessException.class, () -> service.createExpense(7L, request));

        assertEquals(ExpenseErrorCode.CATEGORY_NOT_AVAILABLE, exception.getErrorCode());
        verify(expenses, never()).save(any());
    }

    @Test
    void rejectsExpenseFromClosedMonth() {
        var request = new CreateExpenseRequest(2_000, Instant.parse("2026-11-30T10:00:00Z"), 4L,
                Expense.ExpenseType.DAILY, null, null);

        var exception = assertThrows(BusinessException.class, () -> service.createExpense(7L, request));

        assertEquals(ExpenseErrorCode.CLOSED_MONTH_READ_ONLY, exception.getErrorCode());
        verify(categories, never()).findAvailableById(any(), any());
    }
}
