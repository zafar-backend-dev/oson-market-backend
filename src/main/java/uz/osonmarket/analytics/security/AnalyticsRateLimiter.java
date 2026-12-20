package uz.osonmarket.analytics.security;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;

import uz.osonmarket.analytics.config.AnalyticsLimits;
import uz.osonmarket.analytics.enums.AnalyticsRateScope;
import uz.osonmarket.analytics.exception.AnalyticsRateLimitException;

@Component
public class AnalyticsRateLimiter {

    private static final long WINDOW =
            TimeUnit.MINUTES.toNanos(1);

    private static final int MAX_KEYS = 100000;

    private final AnalyticsLimits limits;

    private final ConcurrentHashMap<Key, Window> windows =
            new ConcurrentHashMap<>();

    public AnalyticsRateLimiter(AnalyticsLimits limits) {
        this.limits = limits;
    }

    public synchronized void requireAllowed(
            UUID subjectId,
            AnalyticsRateScope scope) {

        if (subjectId == null || scope == null) {
            throw new IllegalArgumentException(
                    "Analytics identity required");
        }

        long now = System.nanoTime();

        int limit = switch (scope) {
            case EVENT_BATCH ->
                limits.batchesPerMinute();

            case SESSION_START ->
                limits.sessionsPerMinute();
        };

        Key key = new Key(subjectId, scope);
        Window current = windows.get(key);

        if (current == null
                && windows.size() >= MAX_KEYS) {

            cleanup();

            if (windows.size() >= MAX_KEYS) {
                throw new AnalyticsRateLimitException();
            }
        }

        if (current == null
                || now - current.startedAt() >= WINDOW) {

            windows.put(key, new Window(now, 1));
            return;
        }

        if (current.count() >= limit) {
            throw new AnalyticsRateLimitException();
        }

        windows.put(
                key,
                new Window(
                    current.startedAt(),
                    current.count() + 1
                )
        );
    }

    @Scheduled(fixedDelay = 60000)
    public synchronized void cleanup() {

        long now = System.nanoTime();

        windows.entrySet().removeIf(entry ->
            now - entry.getValue().startedAt() >= WINDOW
        );
    }

    private record Key(
            UUID subjectId,
            AnalyticsRateScope scope) {}

    private record Window(
            long startedAt,
            int count) {}
}