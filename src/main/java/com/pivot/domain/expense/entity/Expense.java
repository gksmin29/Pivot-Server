package com.pivot.domain.expense.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "expense")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Expense {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(nullable = false)
    private long amount;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(name = "category_name_snapshot", nullable = false, length = 30)
    private String categoryNameSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(name = "expense_type", nullable = false, length = 20)
    private ExpenseType expenseType;

    @Column(name = "payment_method_id")
    private Long paymentMethodId;

    @Column(name = "payment_method_name_snapshot", length = 30)
    private String paymentMethodNameSnapshot;

    @Column(length = 500)
    private String memo;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public static Expense create(Long memberId, long amount, Instant occurredAt, Long categoryId,
                                 String categoryName, ExpenseType expenseType, Long paymentMethodId,
                                 String paymentMethodName, String memo, Instant createdAt) {
        Expense expense = new Expense();
        expense.memberId = memberId;
        expense.amount = amount;
        expense.occurredAt = occurredAt;
        expense.categoryId = categoryId;
        expense.categoryNameSnapshot = categoryName;
        expense.expenseType = expenseType;
        expense.paymentMethodId = paymentMethodId;
        expense.paymentMethodNameSnapshot = paymentMethodName;
        expense.memo = memo;
        expense.createdAt = createdAt;
        return expense;
    }

    public enum ExpenseType { DAILY, IRREGULAR }
}
