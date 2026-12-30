package com.pivot.domain.budget.dto;

import com.pivot.domain.budget.entity.MonthlyBudget;

import java.time.LocalDate;

public record BudgetResponse(
        String yearMonth,
        boolean registered,
        Long initialAmount,
        LocalDate appliedFrom,
        Long dailyBaseAmount,
        Long lastDayAmount,
        Long dailyAvailableAmount,
        Long dailyExcessAmount) {

    public BudgetResponse(String yearMonth, boolean registered, Long initialAmount, LocalDate appliedFrom,
                          Long dailyBaseAmount, Long lastDayAmount) {
        this(yearMonth, registered, initialAmount, appliedFrom, dailyBaseAmount, lastDayAmount, null, null);
    }

    public static BudgetResponse unregistered(String yearMonth) {
        return new BudgetResponse(yearMonth, false, null, null, null, null, null, null);
    }

    public static BudgetResponse registered(MonthlyBudget budget, long dailyBaseAmount, long lastDayAmount) {
        return new BudgetResponse(budget.getYearMonth(), true, budget.getInitialAmount(),
                budget.getAppliedFrom(), dailyBaseAmount, lastDayAmount, null, null);
    }

    public static BudgetResponse registered(MonthlyBudget budget, long dailyBaseAmount, long lastDayAmount,
                                            long dailyAvailableAmount, long dailyExcessAmount) {
        return new BudgetResponse(budget.getYearMonth(), true, budget.getInitialAmount(),
                budget.getAppliedFrom(), dailyBaseAmount, lastDayAmount,
                dailyAvailableAmount, dailyExcessAmount);
    }
}
