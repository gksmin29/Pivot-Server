package com.pivot.domain.member;

import com.pivot.domain.member.controller.MemberController;
import com.pivot.domain.member.dto.MemberResponse;
import com.pivot.domain.member.service.MemberCommandService;
import com.pivot.domain.member.service.MemberQueryService;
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
    @Test
    @DisplayName("로그인 POST는 CSRF 없으면 거절하고 CSRF 토큰은 공개 발급한다")
    void csrfRequired() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType("application/json")
                .content("{\"email\":\"user@example.com\",\"password\":\"Example123!\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.token").isNotEmpty());
        verifyNoInteractions(context.getBean(com.pivot.domain.auth.service.AuthService.class));
    }
    @Test
    @DisplayName("CSRF가 유효한 로그인은 Access 응답과 HttpOnly 쿠키를 반환하고 로그아웃은 204다")
    void authEndpoints() throws Exception {
        var auth=context.getBean(com.pivot.domain.auth.service.AuthService.class);
        var expiry=java.time.Instant.now().plusSeconds(900);
        when(auth.login(any())).thenReturn(new com.pivot.domain.auth.service.AuthService.IssuedTokens(
                new com.pivot.domain.auth.dto.TokenResponse("access-fixture", "Bearer", expiry),
                "refresh-fixture", false, expiry));
        mvc.perform(post("/api/v1/auth/login")
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                .contentType("application/json")
                .content("{\"email\":\"user@example.com\",\"password\":\"Example123!\",\"rememberMe\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.accessToken").value("access-fixture"))
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist())
                .andExpect(header().string("Set-Cookie", org.hamcrest.Matchers.containsString("HttpOnly")))
                .andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(post("/api/v1/auth/logout")
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                .cookie(new jakarta.servlet.http.Cookie("refresh_token", "refresh-fixture")))
                .andExpect(status().isNoContent()).andExpect(content().string(""))
                .andExpect(header().string("Set-Cookie",org.hamcrest.Matchers.containsString("Max-Age=0")));
        verify(auth).logout("refresh-fixture");
    }
    @Test
    @DisplayName("본인 조회는 요청의 회원 ID 대신 인증된 회원 ID를 사용한다")
    void myInfo() throws Exception {
        var auth=context.getBean(com.pivot.domain.auth.service.AuthService.class);
        var query=context.getBean(MemberQueryService.class);
        when(auth.authenticate("access-fixture")).thenReturn(
                new com.pivot.domain.auth.service.AuthService.AuthenticatedMember(7L,"session-fixture","ROLE_USER"));
        when(query.getMyInfo(7L)).thenReturn(new MemberResponse(7L,"user@example.com","사용자"));
        mvc.perform(get("/api/v1/members/me").param("memberId","99")
                .header("Authorization","Bearer access-fixture"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data.id").value(7))
                .andExpect(jsonPath("$.data.email").value("user@example.com"))
                .andExpect(jsonPath("$.data.nickname").value("사용자"))
                .andExpect(jsonPath("$.data.length()").value(3));
        verify(query).getMyInfo(7L);
        verify(query,never()).getMyInfo(99L);
    }

    @Test
    @DisplayName("토큰 누락 또는 인증 실패 시 본인 정보 조회를 거절한다")
    void myInfoUnauthorized() throws Exception {
        var auth=context.getBean(com.pivot.domain.auth.service.AuthService.class);
        mvc.perform(get("/api/v1/members/me")).andExpect(status().isUnauthorized());
        for (String token : new String[]{"expired-fixture", "logged-out-fixture"}) {
            when(auth.authenticate(token)).thenThrow(new com.pivot.global.exception.BusinessException(
                    com.pivot.domain.auth.exception.AuthErrorCode.INVALID_TOKEN));
            mvc.perform(get("/api/v1/members/me").header("Authorization","Bearer " + token))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
        }
        verifyNoInteractions(context.getBean(MemberQueryService.class));
    }
    @Configuration
    @EnableWebMvc
    @Import({SecurityConfig.class, MemberController.class, GlobalExceptionHandler.class, com.pivot.domain.auth.controller.AuthController.class})
    static class Config {
        @Bean com.pivot.domain.auth.service.AuthService authService() { return mock(com.pivot.domain.auth.service.AuthService.class); }
        @Bean MemberQueryService queryService() { return mock(MemberQueryService.class); }
        @Bean MemberCommandService service() { return mock(MemberCommandService.class); }
        @Bean ObjectMapper objectMapper() { return new ObjectMapper(); }
    }
}
