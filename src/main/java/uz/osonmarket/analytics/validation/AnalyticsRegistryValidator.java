package uz.osonmarket.analytics.validation;

import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

import uz.osonmarket.analytics.dto.request.AnalyticsEventRequest;
import uz.osonmarket.analytics.enums.AnalyticsElementKind;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;
import uz.osonmarket.analytics.registry.AnalyticsScreenRegistry;
import uz.osonmarket.analytics.registry.AnalyticsElementRegistry;

@Component
public class AnalyticsRegistryValidator {

    private static final Set<String> SCREEN_REQUIRED =
            Set.of(
                "PAGE_ENTERED",
                "PAGE_EXITED",
                "PAGE_REFRESHED",
                "PULL_TO_REFRESH",
                "NAVIGATION_BACK",
                "NAVIGATION_FORWARD",
                "SCROLL_DEPTH"
            );

    private static final Set<String> ELEMENT_REQUIRED =
            Set.of(
                "BUTTON_CLICKED",
                "LINK_CLICKED",
                "ICON_CLICKED",
                "MENU_OPENED",
                "MENU_CLOSED",
                "MODAL_OPENED",
                "MODAL_CLOSED",
                "OPTION_SELECTED",
                "ELEMENT_VISIBLE",
                "ELEMENT_VIEW_DURATION",
                "INPUT_FOCUSED",
                "INPUT_STARTED",
                "INPUT_CHANGED",
                "INPUT_CLEARED",
                "INPUT_BLURRED",
                "INPUT_ABANDONED",
                "INPUT_SUBMITTED"
            );

    private final AnalyticsScreenRegistry screens;
    private final AnalyticsElementRegistry elements;

    public AnalyticsRegistryValidator(
            AnalyticsScreenRegistry screens,
            AnalyticsElementRegistry elements) {

        this.screens = screens;
        this.elements = elements;
    }

    public void validate(
            List<AnalyticsEventRequest> events) {

        for (var event : events) {

            String type = event.eventType();
            String screen = event.screenCode();
            String element = event.elementCode();

            if (screen != null
                    && !screens.contains(screen)) {

                fail("UNKNOWN_ANALYTICS_SCREEN");
            }

            if (SCREEN_REQUIRED.contains(type)
                    && screen == null) {

                fail("ANALYTICS_SCREEN_REQUIRED");
            }

            if (ELEMENT_REQUIRED.contains(type)
                    && element == null) {

                fail("ANALYTICS_ELEMENT_REQUIRED");
            }

            if (element == null) {
                continue;
            }

            var definition = elements.find(
                    screen, element)
                    .orElseThrow(() ->
                        new AnalyticsValidationException(
                            "UNKNOWN_ANALYTICS_ELEMENT"));

            if (type.startsWith("INPUT_")
                    && definition.kind()
                        != AnalyticsElementKind.INPUT) {

                fail("INVALID_ANALYTICS_INPUT");
            }

            if (type.startsWith("INPUT_")
                    && !"CATALOG_SEARCH_INPUT".equals(
                        definition.code())) {

                fail("PRIVATE_INPUT_NOT_ALLOWED");
            }
        }
    }

    private void fail(String code) {
        throw new AnalyticsValidationException(code);
    }
}