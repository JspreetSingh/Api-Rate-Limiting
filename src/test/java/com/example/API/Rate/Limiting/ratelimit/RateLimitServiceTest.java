package com.example.API.Rate.Limiting.ratelimit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RateLimitServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    private RateLimitService rateLimitService;

    @BeforeEach
    void setUp() {
        rateLimitService = new RateLimitService(redisTemplate);
    }

    @Test
    void isAllowed_returnsTrue_whenTokensAvailable() {
        when(redisTemplate.execute(
                any(RedisScript.class),
                eq(List.of("rate:user1:/test")),
                anyString(), anyString(), anyString()
        )).thenReturn(1L);

        assertTrue(rateLimitService.isAllowed("user1", "/test"));
    }

    @Test
    void isAllowed_returnsFalse_whenBucketIsEmpty() {
        when(redisTemplate.execute(
                any(RedisScript.class),
                eq(List.of("rate:user1:/test")),
                anyString(), anyString(), anyString()
        )).thenReturn(0L);

        assertFalse(rateLimitService.isAllowed("user1", "/test"));
    }

    @Test
    void isAllowed_usesIndependentBuckets_forDifferentUsers() {
        when(redisTemplate.execute(
                any(RedisScript.class),
                eq(List.of("rate:user1:/test")),
                anyString(), anyString(), anyString()
        )).thenReturn(0L);

        when(redisTemplate.execute(
                any(RedisScript.class),
                eq(List.of("rate:user2:/test")),
                anyString(), anyString(), anyString()
        )).thenReturn(1L);

        assertFalse(rateLimitService.isAllowed("user1", "/test"));
        assertTrue(rateLimitService.isAllowed("user2", "/test"));

        verify(redisTemplate).execute(any(RedisScript.class), eq(List.of("rate:user1:/test")), anyString(), anyString(), anyString());
        verify(redisTemplate).execute(any(RedisScript.class), eq(List.of("rate:user2:/test")), anyString(), anyString(), anyString());
    }
}
