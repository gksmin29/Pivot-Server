package com.pivot.domain.category.service;

import com.pivot.domain.category.dto.CategoryResponse;
import com.pivot.domain.category.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryQueryService {
    private final CategoryRepository repository;

    public List<CategoryResponse> getCategories(Long memberId) {
        return repository.findByDefaultCategoryTrueOrMemberIdOrderByIdAsc(memberId).stream()
                .map(CategoryResponse::from)
                .toList();
    }
}
