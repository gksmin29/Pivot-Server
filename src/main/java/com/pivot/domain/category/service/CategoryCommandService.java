package com.pivot.domain.category.service;

import com.pivot.domain.category.dto.CategoryResponse;
import com.pivot.domain.category.dto.CreateCategoryRequest;
import com.pivot.domain.category.entity.Category;
import com.pivot.domain.category.exception.CategoryErrorCode;
import com.pivot.domain.category.repository.CategoryRepository;
import com.pivot.global.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
@RequiredArgsConstructor
@Slf4j
public class CategoryCommandService {
    private final CategoryRepository repository;
    private final Clock clock;

    @Transactional
    public CategoryResponse createCategory(Long memberId, CreateCategoryRequest request) {
        Long parentId = request.parentCategoryId();
        if (repository.existsByMemberIdAndParentCategoryIdAndName(memberId, parentId, request.name())) {
            throw new BusinessException(CategoryErrorCode.CATEGORY_ALREADY_EXISTS);
        }
        if (parentId != null) {
            Category parent = repository.findAvailableById(parentId, memberId)
                    .orElseThrow(() -> new BusinessException(CategoryErrorCode.CATEGORY_PARENT_INVALID));
            if (parent.getParentCategoryId() != null) {
                throw new BusinessException(CategoryErrorCode.CATEGORY_PARENT_INVALID);
            }
        }
        Category category = repository.save(Category.createCustom(memberId, request.name(), parentId, clock.instant()));
        log.info("[CategoryCommandService]: 카테고리 등록 성공 memberId={} categoryId={}", memberId, category.getId());
        return CategoryResponse.from(category);
    }
}
