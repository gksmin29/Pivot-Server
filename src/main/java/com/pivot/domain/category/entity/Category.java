package com.pivot.domain.category.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "category")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Category {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id")
    private Long memberId;

    @Column(name = "parent_category_id")
    private Long parentCategoryId;

    @Column(nullable = false, length = 40, unique = true)
    private String code;

    @Column(nullable = false, length = 30)
    private String name;

    @Column(name = "is_default", nullable = false)
    private boolean defaultCategory;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public static Category createDefault(String code, String name, Long parentCategoryId, Instant createdAt) {
        return create(null, code, name, parentCategoryId, true, createdAt);
    }

    public static Category createCustom(Long memberId, String name, Long parentCategoryId, Instant createdAt) {
        return create(memberId, java.util.UUID.randomUUID().toString(), name, parentCategoryId, false, createdAt);
    }

    private static Category create(Long memberId, String code, String name, Long parentCategoryId,
                                   boolean defaultCategory, Instant createdAt) {
        Category category = new Category();
        category.memberId = memberId;
        category.parentCategoryId = parentCategoryId;
        category.code = code;
        category.name = name;
        category.defaultCategory = defaultCategory;
        category.createdAt = createdAt;
        return category;
    }
}
