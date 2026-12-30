package com.pivot.domain.budget.calculator;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;

@Component
public class ExpenseBudgetCalculator {
    private static final long ALLOCATION_UNIT = 10L;

    public DailyBudget calculate(long budgetAmount, YearMonth yearMonth, LocalDate appliedFrom,
                                 LocalDate asOf, Map<LocalDate, Long> dailyExpenses,
                                 Map<LocalDate, Long> irregularExpenses) {
        if (asOf.isBefore(appliedFrom) || asOf.isAfter(yearMonth.atEndOfMonth())) {
            return new DailyBudget(0, 0, 0);
        }

        long carryover = 0;
        long unallocatedAmount = budgetAmount;
        LocalDate date = appliedFrom;
        while (!date.isAfter(asOf)) {
            int remainingDays = yearMonth.lengthOfMonth() - date.getDayOfMonth() + 1;
            long irregularExpense = irregularExpenses.getOrDefault(date, 0L);
            unallocatedAmount -= irregularExpense;

            long dailyBaseAmount = calculateDailyBase(unallocatedAmount, remainingDays);
            long lastDayRemainder = Math.max(0, unallocatedAmount - dailyBaseAmount * remainingDays);
            long amountForDate = dailyBaseAmount;
            if (date.equals(yearMonth.atEndOfMonth())) {
                amountForDate += lastDayRemainder;
            }

            long availableBeforeExpense = amountForDate + carryover;
            long dailyExpense = dailyExpenses.getOrDefault(date, 0L);
            carryover = availableBeforeExpense - dailyExpense;
            unallocatedAmount -= amountForDate;

            if (date.equals(asOf)) {
                return new DailyBudget(Math.max(0, availableBeforeExpense - dailyExpense),
                        Math.max(0, dailyExpense - availableBeforeExpense), amountForDate);
            }
            date = date.plusDays(1);
        }
        return new DailyBudget(0, 0, 0);
    }

    private long calculateDailyBase(long amount, int days) {
        if (amount <= 0 || days <= 0) return 0;
        return amount / (ALLOCATION_UNIT * days) * ALLOCATION_UNIT;
    }

    public record DailyBudget(long availableAmount, long excessAmount, long dailyBaseAmount) {}
}
