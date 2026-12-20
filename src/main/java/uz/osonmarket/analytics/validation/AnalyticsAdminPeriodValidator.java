package uz.osonmarket.analytics.validation;

import java.time.Instant;
import java.time.Duration;

import org.springframework.stereotype.Component;

import uz.osonmarket.analytics.exception.AnalyticsValidationException;

@Component
public class AnalyticsAdminPeriodValidator {

    private static final Duration MAX_PERIOD =
            Duration.ofDays(90);

    public void validate(Instant from, Instant to) {

        if (from == null || to == null) {
            fail("ANALYTICS_PERIOD_REQUIRED");
        }

        if (!from.isBefore(to)) {
            fail("INVALID_ANALYTICS_PERIOD");
        }

        if (Duration.between(from, to)
                .compareTo(MAX_PERIOD) > 0) {

            fail("ANALYTICS_PERIOD_TOO_LARGE");
        }

        if (to.isAfter(
                Instant.now().plusSeconds(300))) {

            fail("ANALYTICS_FUTURE_PERIOD");
        }
    }

    private void fail(String code) {
        throw new AnalyticsValidationException(code);
    }
}