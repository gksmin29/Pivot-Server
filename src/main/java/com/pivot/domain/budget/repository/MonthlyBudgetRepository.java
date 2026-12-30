package com.pivot.domain.budget.repository;

import com.pivot.domain.budget.entity.MonthlyBudget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MonthlyBudgetRepository extends JpaRepository<MonthlyBudget, Long> {
    boolean existsByMemberIdAndYearMonth(Long memberId, String yearMonth);

    Optional<MonthlyBudget> findByMemberIdAndYearMonth(Long memberId, String yearMonth);
}
