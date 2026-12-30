package com.pivot.domain.paymentmethod.dto;

import com.pivot.domain.paymentmethod.entity.PaymentMethod;

public record PaymentMethodResponse(Long id, String name) {
    public static PaymentMethodResponse from(PaymentMethod method) {
        return new PaymentMethodResponse(method.getId(), method.getName());
    }
}
