package com.pivot.domain.expense.repository;

import com.pivot.domain.expense.entity.Expense;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    @Query("select expense from Expense expense where expense.memberId = :memberId "
            + "and (:fromTime is null or expense.occurredAt >= :fromTime) "
            + "and (:toTime is null or expense.occurredAt < :toTime) "
            + "and (:categoryId is null or expense.categoryId = :categoryId) "
            + "and (:expenseType is null or expense.expenseType = :expenseType) "
            + "and (:cursorAt is null or expense.occurredAt < :cursorAt "
            + "or (expense.occurredAt = :cursorAt and expense.id < :cursorId)) "
            + "order by expense.occurredAt desc, expense.id desc")
    List<Expense> findPage(@Param("memberId") Long memberId, @Param("fromTime") Instant from,
                           @Param("toTime") Instant to, @Param("categoryId") Long categoryId,
                           @Param("expenseType") Expense.ExpenseType expenseType,
                           @Param("cursorAt") Instant cursorAt, @Param("cursorId") Long cursorId,
                           Pageable pageable);

    @Query("select expense from Expense expense where expense.memberId = :memberId "
            + "and expense.occurredAt >= :fromTime and expense.occurredAt < :toTime "
            + "order by expense.occurredAt asc, expense.id asc")
    List<Expense> findForBudgetCalculation(@Param("memberId") Long memberId,
                                           @Param("fromTime") Instant from, @Param("toTime") Instant to);

    java.util.Optional<Expense> findByIdAndMemberId(Long id, Long memberId);
}
