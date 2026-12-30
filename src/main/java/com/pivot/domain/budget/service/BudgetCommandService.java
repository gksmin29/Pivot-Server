package com.pivot.domain.budget.service;

import com.pivot.domain.budget.calculator.DailyBudgetCalculator;
import com.pivot.domain.budget.dto.BudgetResponse;
import com.pivot.domain.budget.dto.CreateBudgetRequest;
import com.pivot.domain.budget.entity.MonthlyBudget;
import com.pivot.domain.budget.exception.BudgetErrorCode;
import com.pivot.domain.budget.repository.MonthlyBudgetRepository;
import com.pivot.global.exception.BusinessException;
import com.pivot.global.exception.CommonErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

@Service
@RequiredArgsConstructor
@Slf4j
public class BudgetCommandService {
    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

    private final MonthlyBudgetRepository repository;
    private final DailyBudgetCalculator calculator;
    private final Clock clock;

    @Transactional
    public BudgetResponse createBudget(Long memberId, CreateBudgetRequest request) {
        YearMonth yearMonth = parseYearMonth(request.yearMonth());
        YearMonth currentMonth = YearMonth.from(clock.instant().atZone(KOREA));
        if (!yearMonth.equals(currentMonth)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (repository.existsByMemberIdAndYearMonth(memberId, yearMonth.toString())) {
            log.warn("[BudgetCommandService]: 월 예산 등록 거절 memberId={} yearMonth={} reason=already_exists",
                    memberId, yearMonth);
            throw new BusinessException(BudgetErrorCode.BUDGET_ALREADY_EXISTS);
        }

        LocalDate appliedFrom = clock.instant().atZone(KOREA).toLocalDate();
        Instant createdAt = clock.instant();
        MonthlyBudget budget = MonthlyBudget.create(memberId, yearMonth, request.amount(), appliedFrom, createdAt);
        try {
            budget = repository.saveAndFlush(budget);
        } catch (DataIntegrityViolationException exception) {
            log.warn("[BudgetCommandService]: 월 예산 등록 충돌 memberId={} yearMonth={} reason=unique_constraint",
                    memberId, yearMonth);
            throw new BusinessException(BudgetErrorCode.BUDGET_ALREADY_EXISTS);
        }
        var allocation = calculator.calculate(request.amount(), yearMonth, appliedFrom);
        log.info("[BudgetCommandService]: 월 예산 등록 성공 memberId={} yearMonth={}", memberId, yearMonth);
        return BudgetResponse.registered(budget, allocation.dailyBaseAmount(), allocation.lastDayAmount());
    }

    static YearMonth parseYearMonth(String value) {
        try {
            return YearMonth.parse(value);
        } catch (DateTimeParseException exception) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }
}
