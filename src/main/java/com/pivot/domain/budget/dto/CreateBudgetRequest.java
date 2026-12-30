package com.pivot.domain.budget.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateBudgetRequest(
        @NotBlank @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])") String yearMonth,
        @Min(1) long amount) {
}
