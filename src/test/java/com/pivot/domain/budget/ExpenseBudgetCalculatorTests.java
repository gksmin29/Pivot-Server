package com.pivot.domain.budget;

import com.pivot.domain.budget.calculator.ExpenseBudgetCalculator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExpenseBudgetCalculatorTests {
    private final ExpenseBudgetCalculator calculator = new ExpenseBudgetCalculator();

    @Test
    void subtractsDailyExpenseFromCurrentDayAndCarriesUnusedAmount() {
        var result = calculator.calculate(600_000, YearMonth.of(2026, 6), LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 6, 2), Map.of(LocalDate.of(2026, 6, 1), 10_000L,
                        LocalDate.of(2026, 6, 2), 15_000L), Map.of());

        assertEquals(15_000, result.availableAmount());
        assertEquals(0, result.excessAmount());
    }

    @Test
    void recalculatesRemainingDailyBaseAfterIrregularExpense() {
        var result = calculator.calculate(200_000, YearMonth.of(2026, 6), LocalDate.of(2026, 6, 21),
                LocalDate.of(2026, 6, 21), Map.of(), Map.of(LocalDate.of(2026, 6, 21), 50_000L));

        assertEquals(15_000, result.availableAmount());
        assertEquals(15_000, result.dailyBaseAmount());
    }

    @Test
    void reportsExcessSeparatelyWhenDailySpendingExceedsAvailability() {
        var result = calculator.calculate(100_000, YearMonth.of(2026, 6), LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 6, 1), Map.of(LocalDate.of(2026, 6, 1), 50_000L), Map.of());

        assertEquals(0, result.availableAmount());
        assertEquals(46_670, result.excessAmount());
    }
}
