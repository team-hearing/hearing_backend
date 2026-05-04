package com.example.hearing.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 쓰기 요청(POST/PUT/PATCH/DELETE)에만 적용.
 * Authorization: Bearer <token> 헤더 일치 여부 검사.
 * hearing.admin.token 미설정 시 토큰 검사 건너뜀 (개발 편의).
 */
@Component
@Order(10)
public class AdminAuthFilter extends OncePerRequestFilter {

    private static final Set<String> WRITE_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    @Value("${hearing.admin.token:}")
    private String adminToken;

    @Override
    protected void doFilterInternal(HttpServletRequest req,
                                    HttpServletResponse res,
                                    FilterChain chain) throws IOException, ServletException {
        if (!WRITE_METHODS.contains(req.getMethod())) {
            chain.doFilter(req, res);
            return;
        }
        if (adminToken == null || adminToken.isBlank()) {
            chain.doFilter(req, res);
            return;
        }
        String auth = req.getHeader("Authorization");
        if (("Bearer " + adminToken).equals(auth)) {
            chain.doFilter(req, res);
            return;
        }
        res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"error\":\"Unauthorized\"}");
    }
}
