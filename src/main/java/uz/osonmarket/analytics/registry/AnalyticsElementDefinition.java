package uz.osonmarket.analytics.registry;

import uz.osonmarket.analytics.enums.AnalyticsScreen;
import uz.osonmarket.analytics.enums.AnalyticsElementKind;

public record AnalyticsElementDefinition(
        String code,
        AnalyticsScreen screen,
        AnalyticsElementKind kind) {
}