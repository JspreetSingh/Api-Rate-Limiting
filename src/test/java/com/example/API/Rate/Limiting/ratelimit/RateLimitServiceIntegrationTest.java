package com.example.API.Rate.Limiting.ratelimit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class RateLimitServiceIntegrationTest {

    @Autowired
    private RateLimitService rateLimitService;

    @Autowired
    private StringRedisTemplate redisTemplate;

    private static final String TEST_USER = "integration-test-user";
    private static final String TEST_PATH = "/test";
    private static final String TEST_KEY = "rate:" + TEST_USER + ":" + TEST_PATH;

    @BeforeEach
    void cleanUp() {
        redisTemplate.delete(TEST_KEY);
    }

    @Test
    void initialBucketCreation_createsHashWithFourRemainingTokensAndTtl() {
        assertTrue(rateLimitService.isAllowed(TEST_USER, TEST_PATH));

        Map<Object, Object> entries = redisTemplate.opsForHash().entries(TEST_KEY);
        assertEquals("4", entries.get("tokens"));
        assertNotNull(entries.get("last_refill"));

        Long ttl = redisTemplate.getExpire(TEST_KEY, TimeUnit.SECONDS);
        assertNotNull(ttl);
        assertTrue(ttl > 0 && ttl <= 600);
    }

    @Test
    void fiveTokensConsumed_sixthRequestRejected() {
        for (int i = 0; i < 5; i++) {
            assertTrue(rateLimitService.isAllowed(TEST_USER, TEST_PATH),
                    "Request " + (i + 1) + " should be allowed");
        }

        assertFalse(rateLimitService.isAllowed(TEST_USER, TEST_PATH),
                "6th request should be rejected");
    }

    @Test
    void tokenRefill_afterTwelveSeconds_allowsOneMoreRequest() {
        // Exhaust all 5 tokens
        for (int i = 0; i < 5; i++) {
            assertTrue(rateLimitService.isAllowed(TEST_USER, TEST_PATH));
        }
        assertFalse(rateLimitService.isAllowed(TEST_USER, TEST_PATH));

        // Simulate 12 seconds having elapsed by shifting last_refill back 12s
        long twelveSecondsAgo = (System.currentTimeMillis() / 1000) - 12;
        redisTemplate.opsForHash().put(TEST_KEY, "last_refill", String.valueOf(twelveSecondsAgo));

        assertTrue(rateLimitService.isAllowed(TEST_USER, TEST_PATH),
                "Should allow 1 request after 12s refill");
        assertFalse(rateLimitService.isAllowed(TEST_USER, TEST_PATH),
                "Should reject immediately after consuming the refilled token");
    }

    @Test
    void bucketCapacity_neverExceedsFive() {
        // Consume 1 token (4 left)
        assertTrue(rateLimitService.isAllowed(TEST_USER, TEST_PATH));

        // Simulate 120 seconds having elapsed (10 refill intervals -> would be 14, capped at 5)
        long twoMinutesAgo = (System.currentTimeMillis() / 1000) - 120;
        redisTemplate.opsForHash().put(TEST_KEY, "last_refill", String.valueOf(twoMinutesAgo));

        // Should allow 5 requests, then reject the 6th
        for (int i = 0; i < 5; i++) {
            assertTrue(rateLimitService.isAllowed(TEST_USER, TEST_PATH),
                    "Request " + (i + 1) + " should be allowed");
        }
        assertFalse(rateLimitService.isAllowed(TEST_USER, TEST_PATH),
                "6th request should be rejected because capacity is capped at 5");
    }
}
