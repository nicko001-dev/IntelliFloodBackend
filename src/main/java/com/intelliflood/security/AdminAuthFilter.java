package com.intelliflood.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.intelliflood.exception.ApiErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;

@Component
@Order(1)
public class AdminAuthFilter extends OncePerRequestFilter {

    private final ApiKeyService apiKeyService;
    private final ObjectMapper mapper;

    public AdminAuthFilter(ApiKeyService apiKeyService, ObjectMapper mapper) {
        this.apiKeyService = apiKeyService;
        this.mapper = mapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String path = req.getRequestURI();
        if (path.startsWith("/api/v1/admin") || path.startsWith("/api/v1/authorities")) {
            String key = req.getHeader("X-Admin-Key");
            if (!apiKeyService.isAdminKeyValid(key)) {
                res.setStatus(HttpStatus.UNAUTHORIZED.value());
                res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                mapper.writeValue(res.getWriter(), new ApiErrorResponse(
                        Instant.now(),
                        401,
                        "Unauthorized",
                        "UNAUTHORIZED",
                        "Clé administrateur invalide ou absente (X-Admin-Key)",
                        path,
                        null
                ));
                return;
            }
        }
        chain.doFilter(req, res);
    }
}
