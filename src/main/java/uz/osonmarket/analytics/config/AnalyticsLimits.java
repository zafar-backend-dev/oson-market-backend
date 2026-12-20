package uz.osonmarket.analytics.config;

import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;

@Component
public class AnalyticsLimits {

    private final int batchesPerMinute;
    private final int sessionsPerMinute;
    private final int inactivityMinutes;

    public AnalyticsLimits(
            @Value("${analytics.limits.batches-per-minute:60}")
            int batchesPerMinute,

            @Value("${analytics.limits.sessions-per-minute:10}")
            int sessionsPerMinute,

            @Value("${analytics.limits.inactivity-minutes:30}")
            int inactivityMinutes) {

        if (batchesPerMinute < 1
                || sessionsPerMinute < 1
                || inactivityMinutes < 1) {

            throw new IllegalArgumentException(
                    "Invalid analytics limits");
        }

        this.batchesPerMinute = batchesPerMinute;
        this.sessionsPerMinute = sessionsPerMinute;
        this.inactivityMinutes = inactivityMinutes;
    }

    public int batchesPerMinute() {
        return batchesPerMinute;
    }

    public int sessionsPerMinute() {
        return sessionsPerMinute;
    }

    public int inactivityMinutes() {
        return inactivityMinutes;
    }
}