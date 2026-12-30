package com.pivot.domain.budget.service;

import com.pivot.domain.budget.calculator.DailyBudgetCalculator;
import com.pivot.domain.budget.dto.BudgetResponse;
import com.pivot.domain.budget.repository.MonthlyBudgetRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BudgetQueryService {
    private final MonthlyBudgetRepository repository;
    private final DailyBudgetCalculator calculator;

    public BudgetResponse getBudget(Long memberId, YearMonth yearMonth) {
        var budget = repository.findByMemberIdAndYearMonth(memberId, yearMonth.toString());
        if (budget.isEmpty()) {
            return BudgetResponse.unregistered(yearMonth.toString());
        }
        var entity = budget.get();
        var allocation = calculator.calculate(entity.getInitialAmount(), yearMonth, entity.getAppliedFrom());
        return BudgetResponse.registered(entity, allocation.dailyBaseAmount(), allocation.lastDayAmount());
    }
}
