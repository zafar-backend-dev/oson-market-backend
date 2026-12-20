package uz.osonmarket.analytics.dto.response;

import java.util.List;

public record AnalyticsSubjectPageResponse(
        List<AnalyticsSubjectSummaryResponse> subjects,
        int page,
        int size,
        boolean hasMore) {
}