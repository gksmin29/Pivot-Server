package com.pivot.domain.expense;

import com.pivot.domain.auth.service.AuthService;
import com.pivot.domain.category.controller.CategoryController;
import com.pivot.domain.category.dto.CategoryResponse;
import com.pivot.domain.category.dto.CreateCategoryRequest;
import com.pivot.domain.category.service.CategoryCommandService;
import com.pivot.domain.category.service.CategoryQueryService;
import com.pivot.domain.expense.controller.ExpenseController;
import com.pivot.domain.expense.dto.CreateExpenseRequest;
import com.pivot.domain.expense.dto.ExpensePageResponse;
import com.pivot.domain.expense.dto.ExpenseResponse;
import com.pivot.domain.expense.entity.Expense;
import com.pivot.domain.expense.service.ExpenseCommandService;
import com.pivot.domain.expense.service.ExpenseQueryService;
import com.pivot.domain.paymentmethod.controller.PaymentMethodController;
import com.pivot.domain.paymentmethod.dto.CreatePaymentMethodRequest;
import com.pivot.domain.paymentmethod.dto.PaymentMethodResponse;
import com.pivot.domain.paymentmethod.service.PaymentMethodCommandService;
import com.pivot.domain.paymentmethod.service.PaymentMethodQueryService;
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

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ExpenseManagementApiTests {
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

    @Test
    void registersExpenseAndReturnsDailyBalance() throws Exception {
        when(context.getBean(ExpenseCommandService.class).createExpense(any(), any()))
                .thenReturn(new ExpenseResponse(11L, 4_500, Instant.parse("2026-12-30T10:00:00Z"),
                        4L, "카페·음료", "DAILY", null, null, null, 15_500L, 0L));

        mvc.perform(post("/api/v1/expenses").header("Authorization", "Bearer access-fixture")
                        .contentType("application/json")
                        .content("{\"amount\":4500,\"categoryId\":4,\"expenseType\":\"DAILY\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(11))
                .andExpect(jsonPath("$.data.dailyAvailableAmount").value(15_500));
    }

    @Test
    void returnsCursorPageAndExpenseDetail() throws Exception {
        when(context.getBean(ExpenseQueryService.class).getExpenses(7L, null, null, null, null, null, null))
                .thenReturn(new ExpensePageResponse(List.of(), "next-cursor", true));
        when(context.getBean(ExpenseQueryService.class).getExpense(7L, 11L))
                .thenReturn(new ExpenseResponse(11L, 4_500, Instant.parse("2026-12-30T10:00:00Z"),
                        4L, "카페·음료", "DAILY", null, null, null, null, null));

        mvc.perform(get("/api/v1/expenses").header("Authorization", "Bearer access-fixture"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nextCursor").value("next-cursor"))
                .andExpect(jsonPath("$.data.hasNext").value(true));
        mvc.perform(get("/api/v1/expenses/11").header("Authorization", "Bearer access-fixture"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.categoryName").value("카페·음료"));
    }

    @Test
    void readsAndCreatesCategoriesAndPaymentMethods() throws Exception {
        when(context.getBean(CategoryQueryService.class).getCategories(7L))
                .thenReturn(List.of(new CategoryResponse(4L, 1L, "카페·음료", true)));
        when(context.getBean(CategoryCommandService.class).createCategory(any(), any()))
                .thenReturn(new CategoryResponse(20L, 1L, "간식", false));
        when(context.getBean(PaymentMethodQueryService.class).getPaymentMethods(7L))
                .thenReturn(List.of(new PaymentMethodResponse(2L, "현금")));
        when(context.getBean(PaymentMethodCommandService.class).createPaymentMethod(any(), any()))
                .thenReturn(new PaymentMethodResponse(3L, "체크카드"));

        mvc.perform(get("/api/v1/categories").header("Authorization", "Bearer access-fixture"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].name").value("카페·음료"));
        mvc.perform(post("/api/v1/categories").header("Authorization", "Bearer access-fixture")
                        .contentType("application/json").content("{\"name\":\"간식\",\"parentCategoryId\":1}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.defaultCategory").value(false));
        mvc.perform(get("/api/v1/payment-methods").header("Authorization", "Bearer access-fixture"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].name").value("현금"));
        mvc.perform(post("/api/v1/payment-methods").header("Authorization", "Bearer access-fixture")
                        .contentType("application/json").content("{\"name\":\"체크카드\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.name").value("체크카드"));
    }

    @Test
    void rejectsUnauthenticatedExpenseRequest() throws Exception {
        mvc.perform(get("/api/v1/expenses"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Configuration
    @EnableWebMvc
    @Import({SecurityConfig.class, ExpenseController.class, CategoryController.class,
            PaymentMethodController.class, GlobalExceptionHandler.class})
    static class Config {
        @Bean AuthService authService() { return mock(AuthService.class); }
        @Bean ExpenseCommandService expenseCommandService() { return mock(ExpenseCommandService.class); }
        @Bean ExpenseQueryService expenseQueryService() { return mock(ExpenseQueryService.class); }
        @Bean CategoryCommandService categoryCommandService() { return mock(CategoryCommandService.class); }
        @Bean CategoryQueryService categoryQueryService() { return mock(CategoryQueryService.class); }
        @Bean PaymentMethodCommandService paymentMethodCommandService() { return mock(PaymentMethodCommandService.class); }
        @Bean PaymentMethodQueryService paymentMethodQueryService() { return mock(PaymentMethodQueryService.class); }
        @Bean ObjectMapper objectMapper() { return new ObjectMapper(); }
    }
}
