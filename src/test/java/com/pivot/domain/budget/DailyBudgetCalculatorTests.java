package com.pivot.domain.budget;

import com.pivot.domain.budget.calculator.DailyBudgetCalculator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DailyBudgetCalculatorTests {
    private final DailyBudgetCalculator calculator = new DailyBudgetCalculator();

    // 월 전체 예산을 실제 날짜 수에 맞춰 나누고 마지막 날에 나머지를 배분하는지 확인한다.
    @Test
    void allocatesWholeMonthAcrossActualDaysAndKeepsRemainderForLastDay() {
        var allocation = calculator.calculate(1_000_000, YearMonth.of(2026, 1), LocalDate.of(2026, 1, 1));

        assertEquals(32_250, allocation.dailyBaseAmount());
        assertEquals(32_500, allocation.lastDayAmount());
    }

    // 월중 등록일을 포함해 남은 날짜 수를 계산하는지 확인한다.
    @Test
    void includesRegistrationDayForMidMonthBudget() {
        var allocation = calculator.calculate(400_000, YearMonth.of(2026, 6), LocalDate.of(2026, 6, 11));

        assertEquals(20_000, allocation.dailyBaseAmount());
        assertEquals(20_000, allocation.lastDayAmount());
    }

    // 28일인 달에도 10원 단위 기본액과 마지막 날 나머지를 올바르게 계산하는지 확인한다.
    @Test
    void distributesRemainderOnLastDayWhenMonthHasTwentyEightDays() {
        var allocation = calculator.calculate(100_000, YearMonth.of(2026, 2), LocalDate.of(2026, 2, 1));

        assertEquals(3_570, allocation.dailyBaseAmount());
        assertEquals(3_610, allocation.lastDayAmount());
    }
}
