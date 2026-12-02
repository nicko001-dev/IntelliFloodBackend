package com.intelliflood.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.intelliflood.config.IntelliFloodProperties;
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
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Component
@Order(2)
public class RateLimitFilter extends OncePerRequestFilter {

    private final IntelliFloodProperties props;
    private final ObjectMapper mapper;
    private final Map<String, Deque<Long>> buckets = new ConcurrentHashMap<>();
    private final AtomicLong requestCounter = new AtomicLong();

    public RateLimitFilter(IntelliFloodProperties props, ObjectMapper mapper) {
        this.props = props;
        this.mapper = mapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String path = req.getRequestURI();
        if ("test".equalsIgnoreCase(props.getEnvironment())
                || !path.startsWith("/api/v1/")
                || "/api/v1/health".equals(path)) {
            chain.doFilter(req, res);
            return;
        }

        String ip = clientIp(req);
        long now = System.currentTimeMillis();

        // 1) Limite spécifique par route sensible
        Rule specific = specificRule(req.getMethod(), path);
        if (specific != null && !checkAndConsume(specific.keyPrefix + ":" + ip, specific.limit, specific.windowMs, now, res)) {
            writeTooManyRequests(res, path);
            return;
        }

        // 2) Limite globale anti-saturation par IP sur toute l'API
        int globalLimit = Math.max(1, props.getRateLimit().getGlobalPerMinute());
        if (!checkAndConsume("global:" + ip, globalLimit, 60_000L, now, res)) {
            writeTooManyRequests(res, path);
            return;
        }

        if (requestCounter.incrementAndGet() % 500 == 0) {
            purgeExpired(now);
        }
        chain.doFilter(req, res);
    }

    private record Rule(String keyPrefix, int limit, long windowMs) {}

    private Rule specificRule(String method, String path) {
        if (!"POST".equalsIgnoreCase(method)) return null;
        if ("/api/v1/subscriptions".equals(path)) return new Rule("sub", 10, 3600_000L);
        if ("/api/v1/devices".equals(path)) return new Rule("dev", 60, 3600_000L);
        if ("/api/v1/reports".equals(path)) return new Rule("rep", 20, 3600_000L);
        if (path.startsWith("/api/v1/measurements")) {
            return new Rule("sensor", Math.max(1, props.getRateLimit().getSensorsPerMinute()), 60_000L);
        }
        return null;
    }

    private boolean checkAndConsume(String key, int limit, long windowMs, long now, HttpServletResponse res) {
        Deque<Long> hits = buckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (hits) {
            while (!hits.isEmpty() && now - hits.peekFirst() > windowMs) {
                hits.pollFirst();
            }
            if (hits.size() >= limit) {
                long retryAfterSec = Math.max(1L, (windowMs - (now - hits.peekFirst())) / 1000L);
                res.setHeader("X-RateLimit-Limit", String.valueOf(limit));
                res.setHeader("X-RateLimit-Remaining", "0");
                res.setHeader("Retry-After", String.valueOf(retryAfterSec));
                return false;
            }
            hits.addLast(now);
            res.setHeader("X-RateLimit-Limit", String.valueOf(limit));
            res.setHeader("X-RateLimit-Remaining", String.valueOf(Math.max(0, limit - hits.size())));
            return true;
        }
    }

    private void writeTooManyRequests(HttpServletResponse res, String path) throws IOException {
        res.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(res.getWriter(), new ApiErrorResponse(
                Instant.now(), 429, "Too Many Requests", "RATE_LIMIT_EXCEEDED",
                "Trop de requêtes, réessayez plus tard", path, null
        ));
    }

    private void purgeExpired(long now) {
        buckets.entrySet().removeIf(e -> {
            Deque<Long> q = e.getValue();
            synchronized (q) {
                return q.isEmpty() || (now - q.peekLast() > 3600_000L);
            }
        });
    }

    private String clientIp(HttpServletRequest req) {
        if (props.isTrustProxy()) {
            String fwd = req.getHeader("X-Forwarded-For");
            if (fwd != null && !fwd.isBlank()) return fwd.split(",")[0].trim();
        }
        return req.getRemoteAddr() != null ? req.getRemoteAddr() : "unknown";
    }
}
