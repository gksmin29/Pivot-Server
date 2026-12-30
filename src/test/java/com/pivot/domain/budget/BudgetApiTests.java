package com.pivot.domain.budget;

import com.pivot.domain.auth.service.AuthService;
import com.pivot.domain.budget.controller.BudgetController;
import com.pivot.domain.budget.dto.BudgetResponse;
import com.pivot.domain.budget.dto.CreateBudgetRequest;
import com.pivot.domain.budget.service.BudgetCommandService;
import com.pivot.domain.budget.service.BudgetQueryService;
import com.pivot.global.config.SecurityConfig;
import com.pivot.global.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BudgetApiTests {
    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(Config.class);
        context.refresh();
        mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity()).build();
        when(context.getBean(AuthService.class).authenticate("access-fixture"))
                .thenReturn(new AuthService.AuthenticatedMember(7L, "session-fixture", "ROLE_USER"));
    }

    @AfterEach
    void close() { context.close(); }

    // 인증된 회원 ID로 월 예산을 생성하고 생성 응답을 반환하는지 확인한다.
    @Test
    void createsBudgetForAuthenticatedMember() throws Exception {
        when(context.getBean(BudgetCommandService.class).createBudget(any(), any()))
                .thenReturn(new BudgetResponse("2026-06", true, 400_000L, LocalDate.of(2026, 6, 11),
                        20_000L, 20_000L));

        mvc.perform(post("/api/v1/budgets").header("Authorization", "Bearer access-fixture")
                        .contentType("application/json")
                        .content("{\"yearMonth\":\"2026-06\",\"amount\":400000}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.registered").value(true))
                .andExpect(jsonPath("$.data.dailyBaseAmount").value(20_000));
        verify(context.getBean(BudgetCommandService.class)).createBudget(org.mockito.ArgumentMatchers.eq(7L),
                any(CreateBudgetRequest.class));
    }

    // 미등록 상태를 0원과 구분하고 잘못된 연월 경로를 거절하는지 확인한다.
    @Test
    void returnsUnregisteredStateAndRejectsInvalidYearMonth() throws Exception {
        when(context.getBean(BudgetQueryService.class).getBudget(7L, java.time.YearMonth.of(2026, 6)))
                .thenReturn(BudgetResponse.unregistered("2026-06"));

        mvc.perform(get("/api/v1/budgets/2026-06").header("Authorization", "Bearer access-fixture"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.registered").value(false))
                .andExpect(jsonPath("$.data.initialAmount").doesNotExist());
        mvc.perform(get("/api/v1/budgets/2026-13").header("Authorization", "Bearer access-fixture"))
                .andExpect(status().isBadRequest());
    }

    // 인증되지 않은 요청으로부터 월 예산 API를 보호하는지 확인한다.
    @Test
    void protectsBudgetEndpoints() throws Exception {
        mvc.perform(get("/api/v1/budgets/2026-06"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Configuration
    @EnableWebMvc
    @Import({SecurityConfig.class, BudgetController.class, GlobalExceptionHandler.class})
    static class Config {
        @Bean AuthService authService() { return mock(AuthService.class); }
        @Bean BudgetCommandService commandService() { return mock(BudgetCommandService.class); }
        @Bean BudgetQueryService queryService() { return mock(BudgetQueryService.class); }
        @Bean ObjectMapper objectMapper() { return new ObjectMapper(); }
    }
}
