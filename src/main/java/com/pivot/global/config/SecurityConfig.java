package com.pivot.global.config;

import com.pivot.global.response.CustomResponse;
import tools.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import java.time.Clock;

@Configuration
@org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(10); }
    @Bean Clock clock() { return Clock.systemUTC(); }
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectMapper mapper) throws Exception {
        var signup = PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/v1/members");
        return http.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(AbstractHttpConfigurer::disable).httpBasic(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .csrf(c -> c.ignoringRequestMatchers(signup))
                .authorizeHttpRequests(a -> a
                    .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**",
                            "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll()
                    .requestMatchers(signup).permitAll()
                    .anyRequest().authenticated())
                .exceptionHandling(e -> e
                    .authenticationEntryPoint((request, response, exception) -> {
                        response.setStatus(401);
                        response.setContentType("application/json;charset=UTF-8");
                        response.getWriter().write(mapper.writeValueAsString(CustomResponse.failure(401, "UNAUTHORIZED", "인증이 필요합니다.")));
                    })
                    .accessDeniedHandler((request, response, exception) -> {
                        response.setStatus(403);
                        response.setContentType("application/json;charset=UTF-8");
                        response.getWriter().write(mapper.writeValueAsString(CustomResponse.failure(403, "FORBIDDEN", "접근 권한이 없습니다.")));
                    }))
                .build();
    }
}
