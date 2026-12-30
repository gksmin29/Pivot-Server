package com.pivot.domain.budget.service;

import com.pivot.domain.budget.calculator.DailyBudgetCalculator;
import com.pivot.domain.budget.dto.BudgetResponse;
import com.pivot.domain.budget.repository.MonthlyBudgetRepository;
import com.pivot.domain.budget.calculator.ExpenseBudgetCalculator;
import com.pivot.domain.expense.entity.Expense;
import com.pivot.domain.expense.repository.ExpenseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BudgetQueryService {
    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

    private final MonthlyBudgetRepository repository;
    private final DailyBudgetCalculator calculator;
    private final ExpenseRepository expenses;
    private final ExpenseBudgetCalculator expenseBudgetCalculator;
    private final Clock clock;

    public BudgetResponse getBudget(Long memberId, YearMonth yearMonth) {
        var budget = repository.findByMemberIdAndYearMonth(memberId, yearMonth.toString());
        if (budget.isEmpty()) {
            return BudgetResponse.unregistered(yearMonth.toString());
        }
        var entity = budget.get();
        var allocation = calculator.calculate(entity.getInitialAmount(), yearMonth, entity.getAppliedFrom());
        LocalDate asOf = LocalDate.now(clock.withZone(KOREA));
        if (asOf.isAfter(yearMonth.atEndOfMonth())) asOf = yearMonth.atEndOfMonth();
        var monthlyExpenses = expenses.findForBudgetCalculation(memberId,
                yearMonth.atDay(1).atStartOfDay(KOREA).toInstant(),
                yearMonth.plusMonths(1).atDay(1).atStartOfDay(KOREA).toInstant());
        var dailyExpenses = monthlyExpenses.stream()
                .filter(item -> item.getExpenseType() == Expense.ExpenseType.DAILY)
                .collect(Collectors.groupingBy(item -> item.getOccurredAt().atZone(KOREA).toLocalDate(),
                        Collectors.summingLong(Expense::getAmount)));
        var irregularExpenses = monthlyExpenses.stream()
                .filter(item -> item.getExpenseType() == Expense.ExpenseType.IRREGULAR)
                .collect(Collectors.groupingBy(item -> item.getOccurredAt().atZone(KOREA).toLocalDate(),
                        Collectors.summingLong(Expense::getAmount)));
        var dailyBudget = expenseBudgetCalculator.calculate(entity.getInitialAmount(), yearMonth,
                entity.getAppliedFrom(), asOf, dailyExpenses, irregularExpenses);
        return BudgetResponse.registered(entity, dailyBudget.dailyBaseAmount(), allocation.lastDayAmount(),
                dailyBudget.availableAmount(), dailyBudget.excessAmount());
    }
}
