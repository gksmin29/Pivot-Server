package com.pivot.domain.budget.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;

@Entity
@Table(name = "monthly_budget", uniqueConstraints = @UniqueConstraint(
        name = "uk_monthly_budget_member_month", columnNames = {"member_id", "budget_month"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MonthlyBudget {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "budget_month", nullable = false, length = 7)
    private String yearMonth;

    @Column(name = "initial_amount", nullable = false)
    private long initialAmount;

    @Column(name = "applied_from", nullable = false)
    private LocalDate appliedFrom;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public static MonthlyBudget create(Long memberId, YearMonth yearMonth, long initialAmount,
                                       LocalDate appliedFrom, Instant createdAt) {
        MonthlyBudget budget = new MonthlyBudget();
        budget.memberId = memberId;
        budget.yearMonth = yearMonth.toString();
        budget.initialAmount = initialAmount;
        budget.appliedFrom = appliedFrom;
        budget.createdAt = createdAt;
        return budget;
    }
}
