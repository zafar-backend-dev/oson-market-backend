package uz.osonmarket.analytics.dto.request;

import uz.osonmarket.analytics.enums.AnalyticsChannel;
import uz.osonmarket.analytics.enums.AnalyticsLanguage;

public record AnalyticsSessionRequest(
        AnalyticsChannel channel,
        AnalyticsLanguage language
) {}