package com.pivot.global.jwt;

import com.pivot.domain.auth.service.AuthService;
import com.pivot.global.exception.BusinessException;
import com.pivot.global.response.CustomResponse;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.List;

public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final AuthService auth;
    private final ObjectMapper mapper;
    public JwtAuthenticationFilter(AuthService auth, ObjectMapper mapper) { this.auth=auth; this.mapper=mapper; }
    @Override protected boolean shouldNotFilter(HttpServletRequest request) {
        String path=request.getRequestURI().substring(request.getContextPath().length());
        return !path.startsWith("/api/v1/") || path.startsWith("/api/v1/auth/")
                || ("POST".equals(request.getMethod()) && "/api/v1/members".equals(path));
    }
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header=request.getHeader("Authorization");
        if (header!=null) {
            try {
                if (!header.startsWith("Bearer ")) throw new BusinessException(com.pivot.domain.auth.exception.AuthErrorCode.INVALID_TOKEN);
                var principal=auth.authenticate(header.substring(7));
                var context=SecurityContextHolder.createEmptyContext();
                context.setAuthentication(new UsernamePasswordAuthenticationToken(principal, null,
                        List.of(new SimpleGrantedAuthority(principal.role()))));
                SecurityContextHolder.setContext(context);
            } catch (BusinessException e) {
                SecurityContextHolder.clearContext();
                response.setStatus(401); response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write(mapper.writeValueAsString(CustomResponse.failure(401, e.getErrorCode().getCode(), e.getErrorCode().getMessage())));
                return;
            }
        }
        chain.doFilter(request,response);
    }
}
