package com.careercompass.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Lightweight per-minute rate limiter backed by Caffeine for auth, Piston code execution,
 * and Gemini AI endpoints.
 */
@Component
@ConditionalOnProperty(name = "app.security.rate-limit.enabled", havingValue = "true", matchIfMissing = true)
public class RateLimitFilter extends OncePerRequestFilter {

    private final Cache<String, AtomicInteger> counters = Caffeine.newBuilder()
            .expireAfterWrite(1, TimeUnit.MINUTES)
            .maximumSize(5000)
            .build();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        LimitRule rule = resolveRule(path);
        if (rule == null) {
            filterChain.doFilter(request, response);
            return;
        }

        String actor = resolveActorKey(request);
        String bucketKey = rule.bucket() + ":" + actor;
        AtomicInteger count = counters.get(bucketKey, k -> new AtomicInteger(0));
        if (count != null && count.incrementAndGet() > rule.maxPerMinute()) {
            writeTooManyRequests(response, path, rule.maxPerMinute());
            return;
        }

        filterChain.doFilter(request, response);
    }

    LimitRule resolveRule(String path) {
        if (path == null) {
            return null;
        }
        if (path.startsWith("/api/auth/login") || path.startsWith("/api/auth/register")) {
            return new LimitRule("auth", 20);
        }
        if (path.startsWith("/api/coding/") || path.contains("/coding/run") || path.contains("/coding/submit")) {
            return new LimitRule("coding", 30);
        }
        if (path.equals("/api/roadmap/generate") || path.endsWith("/mcqs") || path.endsWith("/coding")) {
            return new LimitRule("ai", 15);
        }
        return null;
    }

    private String resolveActorKey(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof CustomUserDetails details) {
            return details.getUserId().toString();
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }

    private void writeTooManyRequests(HttpServletResponse response, String path, int limit) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        String body = String.format(
                "{\"timestamp\":\"%s\",\"status\":429,\"error\":\"Too Many Requests\",\"message\":\"Rate limit exceeded (%d requests/minute). Please wait a moment and try again.\",\"path\":\"%s\"}",
                Instant.now(), limit, path);
        response.getWriter().write(body);
    }

    record LimitRule(String bucket, int maxPerMinute) {}
}
