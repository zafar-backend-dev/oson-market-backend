package uz.osonmarket.analytics.validation;

import java.util.Set;

import org.springframework.stereotype.Component;

import uz.osonmarket.analytics.dto.request.AnalyticsTimelineRequest;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;

@Component
public class AnalyticsTimelineValidator {

    private static final Set<String> CHANNELS =
            Set.of("WEB", "APP", "IOS");

    private final AnalyticsAdminPeriodValidator periods;

    public AnalyticsTimelineValidator(
            AnalyticsAdminPeriodValidator periods) {

        this.periods = periods;
    }

    public void validate(AnalyticsTimelineRequest request) {

        if (request == null) {
            fail("ANALYTICS_TIMELINE_REQUIRED");
        }

        periods.validate(
            request.from(),
            request.to());

        if (request.size() < 1
                || request.size() > 100) {

            fail("INVALID_TIMELINE_PAGE_SIZE");
        }

        if (request.channel() != null
                && !CHANNELS.contains(
                    request.channel())) {

            fail("INVALID_TIMELINE_CHANNEL");
        }

        validateCode(request.eventType(), 64);
        validateCode(request.eventCategory(), 32);

        if ((request.cursorTime() == null)
                != (request.cursorEventId() == null)) {

            fail("INVALID_TIMELINE_CURSOR");
        }

        if (request.cursorTime() != null
                && (
                    request.cursorTime().isBefore(
                        request.from())
                    || !request.cursorTime().isBefore(
                        request.to())
                )) {

            fail("TIMELINE_CURSOR_OUTSIDE_PERIOD");
        }
    }

    private void validateCode(
            String value,
            int maxLength) {

        if (value != null
                && (
                    value.length() > maxLength
                    || !value.matches("[A-Z][A-Z0-9_]*")
                )) {

            fail("INVALID_TIMELINE_FILTER");
        }
    }

    private void fail(String code) {

        throw new AnalyticsValidationException(code);
    }
}