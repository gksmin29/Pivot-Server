package com.pivot.domain.expense.dto;

import com.pivot.domain.expense.entity.Expense;

import java.time.Instant;

public record ExpenseResponse(
        Long id,
        long amount,
        Instant occurredAt,
        Long categoryId,
        String categoryName,
        String expenseType,
        Long paymentMethodId,
        String paymentMethodName,
        String memo,
        Long dailyAvailableAmount,
        Long dailyExcessAmount) {
    public static ExpenseResponse from(Expense expense) {
        return from(expense, null, null);
    }

    public static ExpenseResponse from(Expense expense, Long dailyAvailableAmount, Long dailyExcessAmount) {
        return new ExpenseResponse(expense.getId(), expense.getAmount(), expense.getOccurredAt(),
                expense.getCategoryId(), expense.getCategoryNameSnapshot(), expense.getExpenseType().name(),
                expense.getPaymentMethodId(), expense.getPaymentMethodNameSnapshot(), expense.getMemo(),
                dailyAvailableAmount, dailyExcessAmount);
    }
}
