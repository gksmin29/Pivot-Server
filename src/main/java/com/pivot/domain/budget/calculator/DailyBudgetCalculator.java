package com.pivot.domain.budget.calculator;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.YearMonth;

@Component
public class DailyBudgetCalculator {
    public DailyAllocation calculate(long amount, YearMonth yearMonth, LocalDate appliedFrom) {
        int remainingDays = yearMonth.lengthOfMonth() - appliedFrom.getDayOfMonth() + 1;
        long dailyBaseAmount = amount / (10L * remainingDays) * 10L;
        long lastDayAmount = amount - dailyBaseAmount * (remainingDays - 1L);
        return new DailyAllocation(dailyBaseAmount, lastDayAmount);
    }

    public record DailyAllocation(long dailyBaseAmount, long lastDayAmount) {}
}
