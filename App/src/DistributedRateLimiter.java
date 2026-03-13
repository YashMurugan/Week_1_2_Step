import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.time.Instant;
public class DistributedRateLimiter {
    private static final long REFILL_INTERVAL_MS = 3600_000; // 1 hour
    private static final int MAX_TOKENS = 1000;
    static class TokenBucket {
        final AtomicLong tokens;
        final AtomicReference<Instant> lastRefill;
        long windowStart;
        final AtomicLong used;
        TokenBucket(long windowStart) {
            this.tokens = new AtomicLong(MAX_TOKENS);
            this.lastRefill = new AtomicReference<>(Instant.now());
            this.windowStart = windowStart;
            this.used = new AtomicLong(0);
        }
    }
    private final ConcurrentHashMap<String, TokenBucket> clientBuckets = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> resetTimes = new ConcurrentHashMap<>();
    public RateLimitResponse checkRateLimit(String clientId) {
        long now = System.currentTimeMillis();
        long windowStart = now / REFILL_INTERVAL_MS * REFILL_INTERVAL_MS;
        TokenBucket bucket = clientBuckets.computeIfAbsent(clientId,
                k -> new TokenBucket(windowStart));

        if (bucket.windowStart != windowStart) {
            bucket.tokens.set(MAX_TOKENS);
            bucket.used.set(0);
            bucket.windowStart = windowStart;
            bucket.lastRefill.set(Instant.now());
        }
        refillTokens(bucket);
        long remaining = bucket.tokens.get();
        if (remaining > 0) {
            bucket.tokens.decrementAndGet();
            bucket.used.incrementAndGet();
            resetTimes.put(clientId, windowStart + REFILL_INTERVAL_MS);

            return new RateLimitResponse(true, (int)remaining - 1, MAX_TOKENS,
                    (int) bucket.used.get(), windowStart + REFILL_INTERVAL_MS);
        } else {
            long retryAfter = (windowStart + REFILL_INTERVAL_MS - now) / 1000;
            return new RateLimitResponse(false, 0, MAX_TOKENS,
                    (int) bucket.used.get(), windowStart + REFILL_INTERVAL_MS, retryAfter);
        }
    }
    private void refillTokens(TokenBucket bucket) {
        Instant now = Instant.now();
        Instant last = bucket.lastRefill.get();
        if (now.isAfter(last)) {
            long elapsedMs = java.time.Duration.between(last, now).toMillis();
            long tokensToAdd = elapsedMs * MAX_TOKENS / REFILL_INTERVAL_MS;
            bucket.tokens.updateAndGet(t -> Math.min(MAX_TOKENS, t + tokensToAdd));
            bucket.lastRefill.set(now);
        }
    }
    public RateLimitStatus getRateLimitStatus(String clientId) {
        TokenBucket bucket = clientBuckets.get(clientId);
        if (bucket == null) {
            Long reset = resetTimes.get(clientId);
            return new RateLimitStatus(0, MAX_TOKENS, reset != null ? reset : 0L);
        }
        refillTokens(bucket);
        return new RateLimitStatus((int)bucket.used.get(), MAX_TOKENS,
                resetTimes.getOrDefault(clientId, 0L));
    }
    static class RateLimitResponse {
        final boolean allowed;
        final int remaining;
        final int limit;
        final int used;
        final long resetTime;
        final long retryAfter;
        RateLimitResponse(boolean allowed, int remaining, int limit, int used,
                          long resetTime) {
            this.allowed = allowed;
            this.remaining = remaining;
            this.limit = limit;
            this.used = used;
            this.resetTime = resetTime;
            this.retryAfter = 0;
        }
        RateLimitResponse(boolean allowed, int remaining, int limit, int used,
                          long resetTime, long retryAfter) {
            this.allowed = allowed;
            this.remaining = remaining;
            this.limit = limit;
            this.used = used;
            this.resetTime = resetTime;
            this.retryAfter = retryAfter;
        }
        @Override
        public String toString() {
            if (allowed) {
                return String.format("Allowed (%d requests remaining)", remaining);
            } else {
                return String.format("Denied (0 requests remaining, retry after %ds)", retryAfter);
            }
        }
    }
    static class RateLimitStatus {
        final int used, limit;
        final long reset;
        RateLimitStatus(int used, int limit, long reset) {
            this.used = used;
            this.limit = limit;
            this.reset = reset;
        }
        @Override
        public String toString() {
            return String.format("{used: %d, limit: %d, reset: %d}", used, limit, reset);
        }
    }
    public static void main(String[] args) throws InterruptedException {
        DistributedRateLimiter limiter = new DistributedRateLimiter();
        System.out.println(limiter.checkRateLimit("abc123")); // Allowed (999 remaining)
        System.out.println(limiter.checkRateLimit("abc123")); // Allowed (998 remaining)
        for (int i = 0; i < 998; i++) {
            limiter.checkRateLimit("abc123");
        }
        System.out.println(limiter.checkRateLimit("abc123")); // Denied
        System.out.println(limiter.getRateLimitStatus("abc123"));
    }
}
