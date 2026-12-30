package com.pivot.domain.auth.controller;

import com.pivot.domain.auth.dto.*;
import com.pivot.domain.auth.service.AuthService;
import com.pivot.global.response.CustomResponse;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.web.csrf.CsrfToken;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.time.*;

@RestController @RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService auth;
    private final Clock clock;
    private final boolean secure;
    public AuthController(AuthService auth, Clock clock, @Value("${auth.cookie-secure:true}") boolean secure) {
        this.auth=auth;this.clock=clock;this.secure=secure;
    }
    @GetMapping("/csrf")
    @Operation(summary = "CSRF 토큰 발급", description = "로그인, 토큰 재발급, 로그아웃 요청에서 사용할 CSRF 헤더 이름과 토큰을 반환하고 CSRF 쿠키를 설정합니다.")
    @ApiResponse(responseCode = "200", description = "CSRF 토큰 발급 성공", useReturnTypeSchema = true)
    public CustomResponse<CsrfResponse> csrf(
            @io.swagger.v3.oas.annotations.Parameter(hidden = true) CsrfToken token) {
        return CustomResponse.success(new CsrfResponse(token.getHeaderName(), token.getToken()));
    }
    @Operation(summary = "로그인", description = "이메일과 비밀번호를 검증하고 Access Token을 반환합니다. Refresh Token은 HttpOnly 쿠키로 설정합니다.")
    @ApiResponse(responseCode = "200", description = "로그인 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "요청 입력값 오류", content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json", schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = CustomResponse.class)))
    @ApiResponse(responseCode = "401", description = "이메일 또는 비밀번호가 올바르지 않음", content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json", schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = CustomResponse.class)))
    @ApiResponse(responseCode = "403", description = "CSRF 토큰이 없거나 유효하지 않음", content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json", schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = CustomResponse.class)))
    @ApiResponse(responseCode = "429", description = "로그인 실패 횟수 제한", content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json", schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = CustomResponse.class)))
    @io.swagger.v3.oas.annotations.Parameter(name="X-XSRF-TOKEN", in=io.swagger.v3.oas.annotations.enums.ParameterIn.HEADER,
            required=true, description="GET /api/v1/auth/csrf 응답 data.token")
    @PostMapping("/login")
    public CustomResponse<TokenResponse> login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        return tokens(auth.login(request), response);
    }
    @Operation(summary = "Access Token 재발급", description = "Refresh Token 쿠키를 검증하고 교체한 뒤 새 Access Token을 반환합니다.")
    @ApiResponse(responseCode = "200", description = "토큰 재발급 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "Refresh Token이 없거나 만료·무효·재사용됨", content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json", schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = CustomResponse.class)))
    @ApiResponse(responseCode = "403", description = "CSRF 토큰이 없거나 유효하지 않음", content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json", schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = CustomResponse.class)))
    @io.swagger.v3.oas.annotations.Parameter(name="X-XSRF-TOKEN", in=io.swagger.v3.oas.annotations.enums.ParameterIn.HEADER,
            required=true, description="GET /api/v1/auth/csrf 응답 data.token")
    @PostMapping("/refresh")
    public CustomResponse<TokenResponse> refresh(@CookieValue(name="refresh_token", required=false) String token,
                                                 HttpServletResponse response) {
        try { return tokens(auth.refresh(token), response); }
        catch (com.pivot.global.exception.BusinessException e) { clear(response); throw e; }
    }
    @Operation(summary = "로그아웃", description = "현재 Refresh Token에 연결된 로그인 세션을 무효화하고 Refresh Token 쿠키를 삭제합니다.")
    @ApiResponse(responseCode = "204", description = "로그아웃 완료. 응답 본문은 없습니다.")
    @ApiResponse(responseCode = "403", description = "CSRF 토큰이 없거나 유효하지 않음", content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json", schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = CustomResponse.class)))
    @io.swagger.v3.oas.annotations.Parameter(name="X-XSRF-TOKEN", in=io.swagger.v3.oas.annotations.enums.ParameterIn.HEADER,
            required=true, description="GET /api/v1/auth/csrf 응답 data.token")
    @PostMapping("/logout") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@CookieValue(name="refresh_token", required=false) String token, HttpServletResponse response) {
        auth.logout(token); clear(response);
    }
    private CustomResponse<TokenResponse> tokens(AuthService.IssuedTokens tokens, HttpServletResponse response) {
        var cookie=ResponseCookie.from("refresh_token", tokens.refreshToken()).httpOnly(true).secure(secure)
                .sameSite("Lax").path("/api/v1/auth");
        if (tokens.rememberMe()) cookie.maxAge(Duration.between(clock.instant(), tokens.sessionExpiresAt()));
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.build().toString());
        response.setHeader(HttpHeaders.CACHE_CONTROL,"no-store");
        return CustomResponse.success(tokens.response());
    }
    private void clear(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from("refresh_token", "").httpOnly(true)
                .secure(secure).sameSite("Lax").path("/api/v1/auth").maxAge(0).build().toString());
    }
    public record CsrfResponse(String headerName, String token) {}
}
