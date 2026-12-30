package com.pivot.domain.expense.service;

import com.pivot.domain.budget.calculator.ExpenseBudgetCalculator;
import com.pivot.domain.budget.repository.MonthlyBudgetRepository;
import com.pivot.domain.category.entity.Category;
import com.pivot.domain.category.repository.CategoryRepository;
import com.pivot.domain.expense.dto.CreateExpenseRequest;
import com.pivot.domain.expense.dto.ExpenseResponse;
import com.pivot.domain.expense.entity.Expense;
import com.pivot.domain.expense.exception.ExpenseErrorCode;
import com.pivot.domain.expense.repository.ExpenseRepository;
import com.pivot.domain.paymentmethod.entity.PaymentMethod;
import com.pivot.domain.paymentmethod.repository.PaymentMethodRepository;
import com.pivot.global.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExpenseCommandService {
    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

    private final ExpenseRepository expenses;
    private final CategoryRepository categories;
    private final PaymentMethodRepository paymentMethods;
    private final MonthlyBudgetRepository budgets;
    private final ExpenseBudgetCalculator calculator;
    private final Clock clock;

    @Transactional
    public ExpenseResponse createExpense(Long memberId, CreateExpenseRequest request) {
        Instant now = clock.instant();
        Instant occurredAt = request.occurredAt() == null ? now : request.occurredAt();
        if (occurredAt.isAfter(now)) {
            throw new BusinessException(ExpenseErrorCode.FUTURE_EXPENSE_NOT_ALLOWED);
        }
        YearMonth currentMonth = YearMonth.from(now.atZone(KOREA));
        if (!YearMonth.from(occurredAt.atZone(KOREA)).equals(currentMonth)) {
            throw new BusinessException(ExpenseErrorCode.CLOSED_MONTH_READ_ONLY);
        }

        Category category = categories.findAvailableById(request.categoryId(), memberId)
                .filter(item -> item.getParentCategoryId() != null)
                .orElseThrow(() -> new BusinessException(ExpenseErrorCode.CATEGORY_NOT_AVAILABLE));
        PaymentMethod paymentMethod = request.paymentMethodId() == null ? null
                : paymentMethods.findByIdAndMemberId(request.paymentMethodId(), memberId)
                .orElseThrow(() -> new BusinessException(ExpenseErrorCode.PAYMENT_METHOD_NOT_AVAILABLE));

        Expense expense = expenses.save(Expense.create(memberId, request.amount(), occurredAt, category.getId(),
                category.getName(), request.expenseType() == null ? Expense.ExpenseType.DAILY : request.expenseType(),
                paymentMethod == null ? null : paymentMethod.getId(),
                paymentMethod == null ? null : paymentMethod.getName(), request.memo(), now));
        log.info("[ExpenseCommandService]: 소비 등록 성공 memberId={} expenseId={} expenseType={}",
                memberId, expense.getId(), expense.getExpenseType());

        return dailyBudgetResponse(memberId, expense);
    }

    private ExpenseResponse dailyBudgetResponse(Long memberId, Expense expense) {
        YearMonth yearMonth = YearMonth.from(expense.getOccurredAt().atZone(KOREA));
        var budget = budgets.findByMemberIdAndYearMonth(memberId, yearMonth.toString());
        if (budget.isEmpty()) return ExpenseResponse.from(expense);

        LocalDate appliedFrom = budget.get().getAppliedFrom();
        LocalDate asOf = LocalDate.now(clock.withZone(KOREA));
        List<Expense> monthlyExpenses = expenses.findForBudgetCalculation(memberId,
                yearMonth.atDay(1).atStartOfDay(KOREA).toInstant(),
                yearMonth.plusMonths(1).atDay(1).atStartOfDay(KOREA).toInstant());
        Map<LocalDate, Long> dailyExpenses = monthlyExpenses.stream()
                .filter(item -> item.getExpenseType() == Expense.ExpenseType.DAILY)
                .collect(Collectors.groupingBy(item -> item.getOccurredAt().atZone(KOREA).toLocalDate(),
                        Collectors.summingLong(Expense::getAmount)));
        Map<LocalDate, Long> irregularExpenses = monthlyExpenses.stream()
                .filter(item -> item.getExpenseType() == Expense.ExpenseType.IRREGULAR)
                .collect(Collectors.groupingBy(item -> item.getOccurredAt().atZone(KOREA).toLocalDate(),
                        Collectors.summingLong(Expense::getAmount)));
        var dailyBudget = calculator.calculate(budget.get().getInitialAmount(), yearMonth, appliedFrom, asOf,
                dailyExpenses, irregularExpenses);
        return ExpenseResponse.from(expense, dailyBudget.availableAmount(), dailyBudget.excessAmount());
    }
}
