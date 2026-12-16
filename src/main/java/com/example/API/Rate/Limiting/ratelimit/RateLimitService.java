
package com.example.API.Rate.Limiting.ratelimit;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RateLimitService {

    private final StringRedisTemplate redisTemplate;

    private static final int BUCKET_CAPACITY = 5;
    private static final int REFILL_INTERVAL_SECONDS = 12;
    private static final int BUCKET_TTL_SECONDS = 600;

    private static final String TOKEN_BUCKET_SCRIPT = """
        local key = KEYS[1]
        local capacity = tonumber(ARGV[1])
        local refill_interval = tonumber(ARGV[2])
        local now = tonumber(ARGV[3])

        local bucket = redis.call('HMGET', key, 'tokens', 'last_refill')

        local tokens = tonumber(bucket[1])
        local last_refill = tonumber(bucket[2])

        if tokens == nil then
            tokens = capacity
            last_refill = now
        end

        local elapsed = math.max(0, now - last_refill)
        local new_tokens = math.floor(elapsed / refill_interval)

        tokens = math.min(capacity, tokens + new_tokens)

        if new_tokens > 0 then
            last_refill = last_refill + (new_tokens * refill_interval)
        end

        local allowed = 0

        if tokens > 0 then
            tokens = tokens - 1
            allowed = 1
        end

        redis.call('HSET', key,
            'tokens', tokens,
            'last_refill', last_refill)

        redis.call('EXPIRE', key, 600)

        return allowed
        """;

    private final DefaultRedisScript<Long> tokenBucketScript;

    public RateLimitService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;

        this.tokenBucketScript = new DefaultRedisScript<>();
        this.tokenBucketScript.setScriptText(TOKEN_BUCKET_SCRIPT);
        this.tokenBucketScript.setResultType(Long.class);
    }

    public boolean isAllowed(String userId, String path) {

        String key = "rate:" + userId + ":" + path;

        Long result = redisTemplate.execute(
                tokenBucketScript,
                List.of(key),
                String.valueOf(BUCKET_CAPACITY),
                String.valueOf(REFILL_INTERVAL_SECONDS),
                String.valueOf(System.currentTimeMillis() / 1000)
        );

        return result != null && result == 1L;
    }
}
