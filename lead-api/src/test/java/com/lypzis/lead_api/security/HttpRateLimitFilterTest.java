package com.lypzis.lead_api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.HandlerExceptionResolver;

import jakarta.servlet.FilterChain;

@ExtendWith(MockitoExtension.class)
class HttpRateLimitFilterTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private HandlerExceptionResolver handlerExceptionResolver;

    @Captor
    private ArgumentCaptor<String> keyCaptor;

    private HttpRateLimitFilter filter;

    @BeforeEach
    void setUp() {
        filter = new HttpRateLimitFilter(redisTemplate, handlerExceptionResolver);
        ReflectionTestUtils.setField(filter, "enabled", true);
        ReflectionTestUtils.setField(filter, "defaultLimitPerMinute", 300);
        ReflectionTestUtils.setField(filter, "authLoginLimitPerMinute", 10);
        ReflectionTestUtils.setField(filter, "tenantCreateLimitPerMinute", 5);
        ReflectionTestUtils.setField(filter, "webhookPostLimitPerMinute", 120);
        ReflectionTestUtils.setField(filter, "webhookVerifyLimitPerMinute", 30);
    }

    @Test
    void shouldAllowRequestWithinBucketLimit() throws Exception {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(anyString())).thenReturn(1L);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/webhook/whatsapp");
        request.addHeader("Fly-Client-IP", "203.0.113.10");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicBoolean chainInvoked = new AtomicBoolean(false);
        FilterChain chain = (req, res) -> chainInvoked.set(true);

        filter.doFilter(request, response, chain);

        assertThat(chainInvoked).isTrue();
        verify(valueOperations).increment(keyCaptor.capture());
        assertThat(keyCaptor.getValue()).startsWith("rate_limit:http:webhook-post:203.0.113.10:");
        verify(redisTemplate).expire(keyCaptor.getValue(), Duration.ofMinutes(1));
        verifyNoInteractions(handlerExceptionResolver);
    }

    @Test
    void shouldRejectRequestWhenBucketLimitIsExceeded() throws Exception {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(anyString())).thenReturn(11L);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
        request.setRemoteAddr("198.51.100.20");
        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain chain = (req, res) -> {
            throw new AssertionError("Filter chain should not be invoked");
        };

        filter.doFilter(request, response, chain);

        verify(valueOperations).increment(keyCaptor.capture());
        assertThat(keyCaptor.getValue()).startsWith("rate_limit:http:auth-login:198.51.100.20:");
        verify(handlerExceptionResolver).resolveException(
                eq(request),
                eq(response),
                eq(null),
                any(RuntimeException.class));
    }

    @Test
    void shouldUseFirstForwardedIpWhenFlyHeaderIsMissing() throws Exception {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(anyString())).thenReturn(1L);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/tenants");
        request.addHeader("X-Forwarded-For", "192.0.2.1, 198.51.100.2");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {
        });

        verify(valueOperations).increment(keyCaptor.capture());
        assertThat(keyCaptor.getValue()).startsWith("rate_limit:http:tenant-create:192.0.2.1:");
    }

    @Test
    void shouldSkipHealthChecks() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicBoolean chainInvoked = new AtomicBoolean(false);
        filter.doFilter(request, response, (req, res) -> chainInvoked.set(true));

        assertThat(chainInvoked).isTrue();
        verifyNoInteractions(redisTemplate, handlerExceptionResolver);
    }

    @Test
    void shouldFailOpenWhenRedisIsUnavailable() throws Exception {
        when(redisTemplate.opsForValue()).thenThrow(new RuntimeException("redis down"));

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/leads");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicBoolean chainInvoked = new AtomicBoolean(false);
        filter.doFilter(request, response, (req, res) -> chainInvoked.set(true));

        assertThat(chainInvoked).isTrue();
        verify(handlerExceptionResolver, never()).resolveException(any(), any(), any(), any());
    }
}
