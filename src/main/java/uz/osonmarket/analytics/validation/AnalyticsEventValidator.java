package uz.osonmarket.analytics.validation;

import java.time.Instant;
import java.time.Duration;
import java.math.BigDecimal;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import uz.osonmarket.analytics.dto.request.AnalyticsEventRequest;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;

@Component
public class AnalyticsEventValidator {

    private static final Pattern CODE =
            Pattern.compile("[A-Z][A-Z0-9_]*");

    private static final Set<String> SERVER_ONLY = Set.of(
            "ORDER_CREATED",
            "ORDER_CANCELLED",
            "ORDER_COMPLETED",
            "PAYMENT_SUCCEEDED",
            "PAYMENT_FAILED",
            "PAYMENT_CANCELLED",
            "LOGIN_SUCCEEDED",
            "PROFILE_UPDATED",
            "AVATAR_CHANGED",
            "CHAT_MESSAGE_SENT",
            "CHAT_MESSAGE_DELETED",
            "CHAT_VOICE_SENT",
            "CHAT_ATTACHMENT_SENT",
            "CHAT_REACTION_ADDED"
    );

    private static final Set<String> ADVERTISEMENT_EVENTS =
            Set.of(
                    "ADVERTISEMENT_VIEWED",
                    "ADVERTISEMENT_CLICKED",
                    "ADVERTISEMENT_CLOSED",
                    "ADVERTISEMENT_VIEW_DURATION",
                    "ADVERTISEMENT_VIDEO_STARTED",
                    "ADVERTISEMENT_VIDEO_COMPLETED"
            );

    private static final Set<String> ADVERTISEMENT_PLACEMENTS =
            Set.of(
                    "HOME_BANNER",
                    "BETWEEN_CATEGORIES",
                    "BETWEEN_PRODUCTS",
                    "PRODUCT_DETAIL",
                    "HOME_POPUP",
                    "SEARCH_RESULTS"
            );

    private void validateAdvertisementContext(
            AnalyticsEventRequest event) {

        boolean advertisementEvent =
                ADVERTISEMENT_EVENTS.contains(
                        event.eventType());

        if (!advertisementEvent) {
            require(!event.eventType().startsWith(
                            "ADVERTISEMENT_"),
                    "UNKNOWN_ADVERTISEMENT_EVENT");

            require(event.advertisementId() == null
                            && event.advertisementPlacement() == null,
                    "UNEXPECTED_ADVERTISEMENT_CONTEXT");

            return;
        }

        require(event.advertisementId() != null,
                "ADVERTISEMENT_ID_REQUIRED");

        require(event.advertisementPlacement() != null
                        && ADVERTISEMENT_PLACEMENTS.contains(
                                event.advertisementPlacement()),
                "INVALID_ADVERTISEMENT_PLACEMENT");

        require(event.productId() == null
                        && event.categoryId() == null
                        && event.variantId() == null
                        && event.imageId() == null
                        && event.searchId() == null
                        && event.elementCode() == null
                        && event.resultCount() == null
                        && event.resultPosition() == null
                        && event.imagePosition() == null
                        && event.zoomLevel() == null
                        && event.scrollPercent() == null
                        && event.quantity() == null,
                "INVALID_ADVERTISEMENT_CONTEXT");

        if ("ADVERTISEMENT_VIEW_DURATION".equals(
                event.eventType())) {

            require(event.durationMs() != null
                            && event.durationMs() > 0
                            && event.durationMs() <= 86400000L,
                    "INVALID_ADVERTISEMENT_DURATION");

        } else {
            require(event.durationMs() == null,
                    "UNEXPECTED_ADVERTISEMENT_DURATION");
        }

        if ("ADVERTISEMENT_CLOSED".equals(
                event.eventType())) {

            require("HOME_POPUP".equals(
                            event.advertisementPlacement()),
                    "INVALID_ADVERTISEMENT_CLOSE_PLACEMENT");
        }

        // Authoritative campaign, account and session
        // validation is enforced by ingestion before insert.
    }

    public void validateClientEvent(
            AnalyticsEventRequest event,
            Set<String> enabledCodes) {

        require(event != null, "EVENT_REQUIRED");

        require(event.eventId() != null,
                "EVENT_ID_REQUIRED");

        require(event.sequenceNo() != null
                && event.sequenceNo() >= 0,
                "INVALID_SEQUENCE");

        require(event.eventType() != null
                && event.eventType().length() <= 64
                && enabledCodes.contains(event.eventType()),
                "UNKNOWN_EVENT_TYPE");

        require(!SERVER_ONLY.contains(event.eventType()),
                "SERVER_ONLY_EVENT");

        validateAdvertisementContext(event);

        if ("CATEGORY_OPENED".equals(event.eventType())
                || "CATEGORY_VIEW_DURATION".equals(event.eventType())) {

            require(event.categoryId() != null,
                    "CATEGORY_ID_REQUIRED");

            require("CATALOG".equals(event.screenCode()),
                    "INVALID_CATEGORY_SCREEN");

            require(event.productId() == null
                    && event.variantId() == null
                    && event.imageId() == null
                    && event.searchId() == null,
                    "INVALID_CATEGORY_CONTEXT");

            if ("CATEGORY_VIEW_DURATION".equals(event.eventType())) {
                require(event.durationMs() != null
                        && event.durationMs() > 0,
                        "INVALID_CATEGORY_DURATION");
            } else {
                require(event.durationMs() == null,
                        "UNEXPECTED_CATEGORY_DURATION");
            }
        }

        Instant now = Instant.now();

        require(event.occurredAt() != null,
                "EVENT_TIME_REQUIRED");

        require(!event.occurredAt().isAfter(
                now.plus(Duration.ofMinutes(5))),
                "EVENT_TIME_IN_FUTURE");

        require(!event.occurredAt().isBefore(
                now.minus(Duration.ofDays(7))),
                "EVENT_TOO_OLD");

        validateCode(event.screenCode(), 64);
        validateCode(event.elementCode(), 96);

        validateRange(event.resultCount(), 0, 1000000);
        validateRange(event.resultPosition(), 0, 1000000);
        validateRange(event.imagePosition(), 0, 10000);
        validateRange(event.scrollPercent(), 0, 100);
        validateRange(event.quantity(), 0, 100000);

        if (event.durationMs() != null) {
            require(event.durationMs() >= 0
                    && event.durationMs() <= 86400000L,
                    "INVALID_DURATION");
        }

        if (event.zoomLevel() != null) {
            require(event.zoomLevel().compareTo(
                    BigDecimal.ONE) >= 0
                    && event.zoomLevel().compareTo(
                    BigDecimal.valueOf(100)) <= 0
                    && event.zoomLevel().scale() <= 2,
                    "INVALID_ZOOM_LEVEL");
        }

        if (event.eventType().startsWith("PRODUCT_IMAGE_")) {
            require(event.productId() != null,
                    "PRODUCT_ID_REQUIRED");

            require(event.imageId() != null,
                    "IMAGE_ID_REQUIRED");
        }

        if ("PRODUCT_IMAGE_VIEW_DURATION".equals(
                event.eventType())
                || "PRODUCT_VIEW_DURATION".equals(
                event.eventType())
                || "CATEGORY_VIEW_DURATION".equals(
                event.eventType())
                || "ELEMENT_VIEW_DURATION".equals(
                event.eventType())) {

            require(event.durationMs() != null,
                    "DURATION_REQUIRED");
        }

        if (event.eventType().startsWith("SEARCH_")) {
            require(event.searchId() != null,
                    "SEARCH_ID_REQUIRED");
        }

        if ("SEARCH_RESULT_CLICKED".equals(
                event.eventType())) {

            require(event.productId() != null,
                    "PRODUCT_ID_REQUIRED");

            require(event.resultPosition() != null,
                    "RESULT_POSITION_REQUIRED");
        }
    }

    private void validateCode(String value, int maxLength) {

        if (value == null) {
            return;
        }

        require(value.length() <= maxLength
                && CODE.matcher(value).matches(),
                "INVALID_ANALYTICS_CODE");
    }

    private void validateRange(
            Integer value,
            int min,
            int max) {

        if (value != null) {
            require(value >= min && value <= max,
                    "VALUE_OUT_OF_RANGE");
        }
    }

    private void require(boolean condition, String code) {
        if (!condition) {
            throw new AnalyticsValidationException(code);
        }
    }
}