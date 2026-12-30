package com.pivot.domain.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(
        @NotBlank @Size(max = 30) String name,
        Long parentCategoryId) {
    public CreateCategoryRequest {
        name = name == null ? null : name.strip();
    }
}
