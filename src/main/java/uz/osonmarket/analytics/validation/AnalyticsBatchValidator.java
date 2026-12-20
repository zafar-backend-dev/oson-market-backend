package uz.osonmarket.analytics.validation;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Component;

import uz.osonmarket.analytics.dto.request.AnalyticsBatchRequest;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;

@Component
public class AnalyticsBatchValidator {

    public static final int MAX_BATCH_SIZE = 100;

    private final AnalyticsEventValidator eventValidator;

    public AnalyticsBatchValidator(
            AnalyticsEventValidator eventValidator) {

        this.eventValidator = eventValidator;
    }

    public void validate(
            AnalyticsBatchRequest request,
            Set<String> enabledCodes) {

        if (request == null
                || request.sessionId() == null
                || request.events() == null
                || request.events().isEmpty()
                || request.events().size() > MAX_BATCH_SIZE) {

            throw new AnalyticsValidationException(
                    "INVALID_ANALYTICS_BATCH");
        }

        Set<UUID> eventIds = new HashSet<>();
        Set<Long> sequences = new HashSet<>();

        for (var event : request.events()) {

            eventValidator.validateClientEvent(
                    event, enabledCodes);

            if (!eventIds.add(event.eventId())
                    || !sequences.add(event.sequenceNo())) {

                throw new AnalyticsValidationException(
                        "DUPLICATE_BATCH_EVENT");
            }
        }
    }
}