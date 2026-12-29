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
    public CustomResponse<CsrfResponse> csrf(CsrfToken token) {
        return CustomResponse.success(new CsrfResponse(token.getHeaderName(), token.getToken()));
    }
    @io.swagger.v3.oas.annotations.Parameter(name="X-XSRF-TOKEN", in=io.swagger.v3.oas.annotations.enums.ParameterIn.HEADER,
            required=true, description="GET /api/v1/auth/csrf 응답 data.token")
    @PostMapping("/login")
    public CustomResponse<TokenResponse> login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        return tokens(auth.login(request), response);
    }
    @io.swagger.v3.oas.annotations.Parameter(name="X-XSRF-TOKEN", in=io.swagger.v3.oas.annotations.enums.ParameterIn.HEADER,
            required=true, description="GET /api/v1/auth/csrf 응답 data.token")
    @PostMapping("/refresh")
    public CustomResponse<TokenResponse> refresh(@CookieValue(name="refresh_token", required=false) String token,
                                                 HttpServletResponse response) {
        try { return tokens(auth.refresh(token), response); }
        catch (com.pivot.global.exception.BusinessException e) { clear(response); throw e; }
    }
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
