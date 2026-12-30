package com.pivot.domain.category.dto;

import com.pivot.domain.category.entity.Category;

public record CategoryResponse(Long id, Long parentCategoryId, String name, boolean defaultCategory) {
    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId(), category.getParentCategoryId(),
                category.getName(), category.isDefaultCategory());
    }
}
