package com.pivot.domain.expense;

import com.pivot.domain.expense.entity.Expense;
import com.pivot.domain.expense.exception.ExpenseErrorCode;
import com.pivot.domain.expense.repository.ExpenseRepository;
import com.pivot.domain.expense.service.ExpenseQueryService;
import com.pivot.global.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;
import org.mockito.ArgumentCaptor;

class ExpenseQueryServiceTests {
    private final ExpenseRepository repository = mock(ExpenseRepository.class);
    private final ExpenseQueryService service = new ExpenseQueryService(repository);

    @Test
    void cursorContainsTheLastItemPositionAndIsUsedForNextPage() {
        Expense first = expense(9L, Instant.parse("2026-12-30T08:00:00Z"));
        Expense second = expense(8L, Instant.parse("2026-12-30T07:00:00Z"));
        when(repository.findPage(eq(7L), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(List.of(first, second));
        var firstPage = service.getExpenses(7L, null, null, null, null, null, 1);

        assertTrue(firstPage.hasNext());
        assertEquals(1, firstPage.items().size());
        assertTrue(firstPage.nextCursor() != null && !firstPage.nextCursor().isBlank());

        clearInvocations(repository);
        when(repository.findPage(eq(7L), isNull(), isNull(), isNull(), isNull(), any(Instant.class),
                any(Long.class), any(Pageable.class))).thenReturn(List.of(second));
        var secondPage = service.getExpenses(7L, null, null, null, null, firstPage.nextCursor(), 1);

        ArgumentCaptor<Instant> cursorTime = ArgumentCaptor.forClass(Instant.class);
        ArgumentCaptor<Long> cursorId = ArgumentCaptor.forClass(Long.class);
        verify(repository).findPage(eq(7L), isNull(), isNull(), isNull(), isNull(), cursorTime.capture(),
                cursorId.capture(), any(Pageable.class));
        assertEquals(first.getOccurredAt(), cursorTime.getValue());
        assertEquals(first.getId(), cursorId.getValue());
        assertEquals(1, secondPage.items().size());
    }

    @Test
    void rejectsMalformedCursorWithoutQueryingRepository() {
        var exception = assertThrows(BusinessException.class,
                () -> service.getExpenses(7L, null, null, null, null, "not-a-cursor", null));

        assertEquals(ExpenseErrorCode.INVALID_CURSOR, exception.getErrorCode());
        verifyNoInteractions(repository);
    }

    private Expense expense(Long id, Instant occurredAt) {
        Expense expense = mock(Expense.class);
        when(expense.getId()).thenReturn(id);
        when(expense.getOccurredAt()).thenReturn(occurredAt);
        when(expense.getAmount()).thenReturn(1_000L);
        when(expense.getCategoryId()).thenReturn(1L);
        when(expense.getCategoryNameSnapshot()).thenReturn("식사");
        when(expense.getExpenseType()).thenReturn(Expense.ExpenseType.DAILY);
        return expense;
    }
}
