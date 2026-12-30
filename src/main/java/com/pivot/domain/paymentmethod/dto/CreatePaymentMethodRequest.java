package com.pivot.domain.paymentmethod.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePaymentMethodRequest(@NotBlank @Size(max = 30) String name) {
    public CreatePaymentMethodRequest {
        name = name == null ? null : name.strip();
    }
}
