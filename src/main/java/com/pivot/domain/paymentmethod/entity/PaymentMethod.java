package com.pivot.domain.paymentmethod.entity;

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

@Entity
@Table(name = "payment_method", uniqueConstraints = @UniqueConstraint(
        name = "uk_payment_method_member_name", columnNames = {"member_id", "name"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PaymentMethod {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(nullable = false, length = 30)
    private String name;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public static PaymentMethod create(Long memberId, String name, Instant createdAt) {
        PaymentMethod method = new PaymentMethod();
        method.memberId = memberId;
        method.name = name;
        method.createdAt = createdAt;
        return method;
    }
}
