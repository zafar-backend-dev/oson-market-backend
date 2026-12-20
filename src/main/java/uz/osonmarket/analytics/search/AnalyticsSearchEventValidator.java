package uz.osonmarket.analytics.search;

import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

import uz.osonmarket.analytics.enums.AnalyticsSearchEvent;
import uz.osonmarket.analytics.dto.request.AnalyticsEventRequest;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;

@Component
public class AnalyticsSearchEventValidator {

    private static final Set<String> SEARCH_SCREENS =
            Set.of("SEARCH", "SEARCH_RESULTS");

    public void validate(
            List<AnalyticsEventRequest> events) {

        for (var event : events) {

            if (!event.eventType().startsWith("SEARCH_")) {
                continue;
            }

            validateEvent(event);
        }
    }

    private void validateEvent(
            AnalyticsEventRequest event) {

        AnalyticsSearchEvent type;

        try {
            type = AnalyticsSearchEvent.valueOf(
                    event.eventType());
        } catch (IllegalArgumentException ex) {
            fail("UNKNOWN_SEARCH_EVENT");
            return;
        }

        if (event.searchId() == null) {
            fail("SEARCH_ID_REQUIRED");
        }

        if (event.screenCode() == null
                || !SEARCH_SCREENS.contains(
                    event.screenCode())) {

            fail("INVALID_SEARCH_SCREEN");
        }

        if (event.imageId() != null
                || event.variantId() != null
                || event.categoryId() != null
                || event.imagePosition() != null
                || event.zoomLevel() != null
                || event.scrollPercent() != null
                || event.quantity() != null) {

            fail("INVALID_SEARCH_METADATA");
        }

        if (type != AnalyticsSearchEvent.SEARCH_RESULT_CLICKED
                && (event.productId() != null
                    || event.resultPosition() != null)) {

            fail("UNEXPECTED_SEARCH_PRODUCT");
        }

        switch (type) {

            case SEARCH_RESULTS -> {

                if (event.resultCount() == null
                        || event.resultCount() < 1) {

                    fail("SEARCH_RESULT_COUNT_REQUIRED");
                }
            }

            case SEARCH_NO_RESULTS -> {

                if (event.resultCount() == null
                        || event.resultCount() != 0) {

                    fail("INVALID_EMPTY_SEARCH_RESULT");
                }
            }

            case SEARCH_RESULT_CLICKED -> {

                if (event.productId() == null
                        || event.resultPosition() == null
                        || event.resultPosition() < 1) {

                    fail("INVALID_SEARCH_RESULT_CLICK");
                }

                if (event.resultCount() != null
                        && event.resultPosition()
                            > event.resultCount()) {

                    fail("INVALID_SEARCH_RESULT_POSITION");
                }
            }

            default -> {

                if (event.resultCount() != null) {
                    fail("UNEXPECTED_SEARCH_RESULT_COUNT");
                }
            }
        }
    }

    private void fail(String code) {
        throw new AnalyticsValidationException(code);
    }
}