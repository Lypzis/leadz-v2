package com.lypzis.lead_api.security;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.lypzis.lead_api.exception.RateLimitExceededException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
@Slf4j
public class HttpRateLimitFilter extends OncePerRequestFilter {

    private static final String FLY_CLIENT_IP_HEADER = "Fly-Client-IP";
    private static final String X_FORWARDED_FOR_HEADER = "X-Forwarded-For";

    private final StringRedisTemplate redisTemplate;
    private final HandlerExceptionResolver handlerExceptionResolver;

    @Value("${app.rate-limit.http.enabled:true}")
    private boolean enabled;

    @Value("${app.rate-limit.http.default-limit-per-minute:300}")
    private int defaultLimitPerMinute;

    @Value("${app.rate-limit.http.auth-login-limit-per-minute:10}")
    private int authLoginLimitPerMinute;

    @Value("${app.rate-limit.http.tenant-create-limit-per-minute:5}")
    private int tenantCreateLimitPerMinute;

    @Value("${app.rate-limit.http.webhook-post-limit-per-minute:120}")
    private int webhookPostLimitPerMinute;

    @Value("${app.rate-limit.http.webhook-verify-limit-per-minute:30}")
    private int webhookVerifyLimitPerMinute;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        if (!enabled || isHealthCheck(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        RateLimitBucket bucket = resolveBucket(request);
        String clientIp = resolveClientIp(request);

        if (!allow(bucket, clientIp)) {
            log.warn("HTTP rate limit exceeded bucket={} clientIp={} path={} method={}",
                    bucket.name(),
                    clientIp,
                    request.getRequestURI(),
                    request.getMethod());
            handlerExceptionResolver.resolveException(
                    request,
                    response,
                    null,
                    new RateLimitExceededException("Rate limit exceeded"));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean isHealthCheck(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/actuator/health");
    }

    private RateLimitBucket resolveBucket(HttpServletRequest request) {
        String method = request.getMethod();
        String path = request.getRequestURI();

        if ("POST".equalsIgnoreCase(method) && "/auth/login".equals(path)) {
            return new RateLimitBucket("auth-login", authLoginLimitPerMinute);
        }
        if ("POST".equalsIgnoreCase(method) && "/tenants".equals(path)) {
            return new RateLimitBucket("tenant-create", tenantCreateLimitPerMinute);
        }
        if ("POST".equalsIgnoreCase(method) && "/webhook/whatsapp".equals(path)) {
            return new RateLimitBucket("webhook-post", webhookPostLimitPerMinute);
        }
        if ("GET".equalsIgnoreCase(method) && "/webhook/whatsapp".equals(path)) {
            return new RateLimitBucket("webhook-verify", webhookVerifyLimitPerMinute);
        }
        return new RateLimitBucket("default", defaultLimitPerMinute);
    }

    private boolean allow(RateLimitBucket bucket, String clientIp) {
        try {
            String minute = Instant.now()
                    .truncatedTo(ChronoUnit.MINUTES)
                    .toString();
            String key = "rate_limit:http:" + bucket.name() + ":" + clientIp + ":" + minute;

            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1) {
                redisTemplate.expire(key, Duration.ofMinutes(1));
            }

            return count != null && count <= bucket.limitPerMinute();
        } catch (Exception ex) {
            log.warn("Redis unavailable, skipping HTTP rate limit");
            return true;
        }
    }

    private String resolveClientIp(HttpServletRequest request) {
        String flyClientIp = trimToNull(request.getHeader(FLY_CLIENT_IP_HEADER));
        if (flyClientIp != null) {
            return flyClientIp;
        }

        String forwardedFor = trimToNull(request.getHeader(X_FORWARDED_FOR_HEADER));
        if (forwardedFor != null) {
            int commaIndex = forwardedFor.indexOf(',');
            return commaIndex >= 0 ? forwardedFor.substring(0, commaIndex).trim() : forwardedFor;
        }

        return request.getRemoteAddr();
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private record RateLimitBucket(String name, int limitPerMinute) {
    }
}
