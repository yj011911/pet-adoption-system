package com.example.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

import com.example.security.JwtAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 禁用 CSRF（JWT 项目不需要 CSRF 令牌）
                .csrf(csrf -> csrf.disable())

                // 无状态会话（不创建/使用 HttpSession）
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                // 安全响应头
                .headers(headers -> headers
                        // 防止点击劫持
                        .frameOptions(frame -> frame.deny())
                        // 防止 MIME 类型嗅探
                        .contentTypeOptions(ct -> {})
                        // XSS 防护
                        .xssProtection(xss -> {})
                        // Referrer 策略
                        .referrerPolicy(ref -> ref
                                .policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)
                        )
                )

                // 请求授权规则
                .authorizeHttpRequests(auth -> auth
                        // 公开接口：登录、注册、首页、静态资源
                        .requestMatchers(
                                "/auth/login",
                                "/auth/register",
                                "/auth/refresh",
                                "/auth/reset-password-sms",
                                "/",
                                "/index.html",
                                "/hello",
                                "/announcements/published",
                                "/sms/**",
                                "/images/**",
                                "/ws/**",
                                "/topic/**",
                                "/doc.html",
                                "/webjars/**",
                                "/swagger-resources/**",
                                "/v3/api-docs/**"
                        ).permitAll()
                        // 其余所有接口需要认证（具体权限由 JwtInterceptor 进一步校验）
                        .anyRequest().authenticated()
                )

                // 异常处理：未认证/Token过期返回 401，@PreAuthorize 拒绝时返回 403（均为 JSON 而非 HTML）
                .exceptionHandling(ex -> ex
                        // 未登录或 Token 无效/过期：返回 401，前端据此触发 refresh token 自动刷新
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(401);
                            response.setCharacterEncoding("UTF-8");
                            response.setContentType("application/json; charset=utf-8");
                            response.getWriter().write("{\"code\":401,\"message\":\"未登录或 Token 已过期\"}");
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(403);
                            response.setCharacterEncoding("UTF-8");
                            response.setContentType("application/json; charset=utf-8");
                            response.getWriter().write("{\"code\":403,\"message\":\"权限不足，仅管理员可访问\"}");
                        })
                )

                // 在 Spring Security 认证过滤器之前插入 JWT 过滤器
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
