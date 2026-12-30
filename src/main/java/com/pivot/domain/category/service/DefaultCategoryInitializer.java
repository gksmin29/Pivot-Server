package com.pivot.domain.category.service;

import com.pivot.domain.category.entity.Category;
import com.pivot.domain.category.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DefaultCategoryInitializer implements ApplicationRunner {
    private static final List<DefaultCategory> DEFAULTS = List.of(
            new DefaultCategory("FOOD", "식비", List.of("식사", "카페·음료", "간식")),
            new DefaultCategory("TRANSPORT", "교통", List.of("대중교통", "택시", "차량")),
            new DefaultCategory("LIVING", "주거·생활", List.of("월세", "공과금", "생필품")),
            new DefaultCategory("SHOPPING", "쇼핑", List.of("의류", "전자기기", "기타 쇼핑")),
            new DefaultCategory("HEALTH", "건강", List.of("병원·약국", "운동")),
            new DefaultCategory("LEISURE", "문화·여가", List.of("취미", "여행", "문화생활")),
            new DefaultCategory("EDUCATION", "교육", List.of("도서·학습", "교육 서비스")),
            new DefaultCategory("EVENT", "경조사", List.of("선물", "경조사비")));

    private final CategoryRepository repository;
    private final Clock clock;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (DefaultCategory definition : DEFAULTS) {
            Category parent = repository.findByCode(definition.code())
                    .orElseGet(() -> repository.save(Category.createDefault(definition.code(), definition.name(), null,
                            clock.instant())));
            for (int index = 0; index < definition.children().size(); index++) {
                String code = definition.code() + "_" + (index + 1);
                if (repository.findByCode(code).isEmpty()) {
                    repository.save(Category.createDefault(code, definition.children().get(index), parent.getId(),
                            clock.instant()));
                }
            }
        }
    }

    private record DefaultCategory(String code, String name, List<String> children) {}
}
