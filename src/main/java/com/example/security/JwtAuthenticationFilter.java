package com.example.security;

import com.example.service.JwtBlacklistService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * JWT 认证过滤器：解析 JWT Token 并设置 Spring Security 上下文。
 * 同时检查 JWT 黑名单，已登出的 token 直接拒绝。
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private JwtBlacklistService jwtBlacklistService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                // 1. 检查 JWT 黑名单（已登出的 token）
                if (jwtBlacklistService.isBlacklisted(token)) {
                    response.setStatus(401);
                    response.setCharacterEncoding("UTF-8");
                    response.setContentType("application/json; charset=utf-8");
                    response.getWriter().write("{\"code\":401,\"message\":\"Token 已失效，请重新登录\"}");
                    return;
                }

                String username = jwtUtil.extractUsername(token);
                int role = jwtUtil.extractRole(token);

                // 2. 检查密码修改标记：改密码前签发的旧 token 一律拒绝（其他设备强制下线）
                java.util.Date issuedAt = jwtUtil.extractIssuedAt(token);
                if (issuedAt != null && jwtBlacklistService.isIssuedBeforePasswordChange(username, issuedAt.getTime())) {
                    response.setStatus(401);
                    response.setCharacterEncoding("UTF-8");
                    response.setContentType("application/json; charset=utf-8");
                    response.getWriter().write("{\"code\":401,\"message\":\"密码已修改，请重新登录\"}");
                    return;
                }

                // 设置认证信息到 Spring Security 上下文
                List<SimpleGrantedAuthority> authorities = List.of(
                        new SimpleGrantedAuthority("ROLE_" + (role == 1 ? "ADMIN" : "USER"))
                );
                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(username, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (Exception e) {
                // Token 无效，不设置认证信息，由后续拦截器处理
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}
