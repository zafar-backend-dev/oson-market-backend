package uz.osonmarket.analytics.search;

import java.util.UUID;
import java.util.List;

import org.springframework.stereotype.Component;

import uz.osonmarket.analytics.dto.request.AnalyticsEventRequest;
import uz.osonmarket.analytics.repository.AnalyticsSearchResultRepository;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;

@Component
public class AnalyticsSearchResultValidator {

    private final AnalyticsSearchResultRepository results;

    public AnalyticsSearchResultValidator(
            AnalyticsSearchResultRepository results) {

        this.results = results;
    }

    public void validate(
            UUID sessionId,
            List<AnalyticsEventRequest> events) {

        for (var event : events) {

            if (!"SEARCH_RESULT_CLICKED".equals(
                    event.eventType())) {
                continue;
            }

            if (!results.matches(
                    event.searchId(),
                    sessionId,
                    event.resultPosition(),
                    event.productId())) {

                throw new AnalyticsValidationException(
                    "SEARCH_RESULT_PRODUCT_MISMATCH");
            }
        }
    }
}