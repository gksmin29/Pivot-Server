package com.pivot.domain.category.repository;

import com.pivot.domain.category.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findByDefaultCategoryTrueOrMemberIdOrderByIdAsc(Long memberId);

    @Query("select category from Category category where category.id = :id "
            + "and (category.defaultCategory = true or category.memberId = :memberId)")
    Optional<Category> findAvailableById(@Param("id") Long id, @Param("memberId") Long memberId);

    Optional<Category> findByCode(String code);

    boolean existsByMemberIdAndParentCategoryIdAndName(Long memberId, Long parentCategoryId, String name);
}
