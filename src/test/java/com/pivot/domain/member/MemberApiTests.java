package com.pivot.domain.member;

import com.pivot.domain.member.controller.MemberController;
import com.pivot.domain.member.dto.MemberResponse;
import com.pivot.domain.member.service.MemberCommandService;
import com.pivot.global.config.SecurityConfig;
import com.pivot.global.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.*;
import org.springframework.context.annotation.*;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.ObjectMapper;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MemberApiTests {
    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;
    @BeforeEach
    void setUp() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(Config.class);
        context.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }
    @AfterEach
    void close() { context.close(); }

    @Test
    @DisplayName("인증 없이 가입하면 201 공통 응답을 반환한다")
    void signup() throws Exception {
        when(context.getBean(MemberCommandService.class).createMember(any()))
                .thenReturn(new MemberResponse(1L, "user@example.com", "사용자"));
        mvc.perform(post("/api/v1/members").contentType("application/json")
                .content("{\"email\":\"user@example.com\",\"password\":\"Example123!\",\"nickname\":\"사용자\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());
    }
    @Test
    @DisplayName("잘못된 가입 입력은 400이고 보호 경로는 401이다")
    void rejected() throws Exception {
        mvc.perform(post("/api/v1/members").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        mvc.perform(get("/api/v1/private"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        verifyNoInteractions(context.getBean(MemberCommandService.class));
    }
    @Configuration
    @EnableWebMvc
    @Import({SecurityConfig.class, MemberController.class, GlobalExceptionHandler.class})
    static class Config {
        @Bean MemberCommandService service() { return mock(MemberCommandService.class); }
        @Bean ObjectMapper objectMapper() { return new ObjectMapper(); }
    }
}
