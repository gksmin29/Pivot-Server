package com.pivot.domain.expense.dto;

import com.pivot.domain.expense.entity.Expense.ExpenseType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreateExpenseRequest(
        @Min(1) @Max(999_999_999) long amount,
        Instant occurredAt,
        @NotNull Long categoryId,
        ExpenseType expenseType,
        Long paymentMethodId,
        @Size(max = 500) String memo) {
    public CreateExpenseRequest {
        memo = memo == null ? null : memo.strip();
    }
}
