package uz.osonmarket.analytics.dto.response;

import java.util.List;

public record AnalyticsPlatformReportPage<T>(
        List<T> items,
        int page,
        int size,
        boolean hasMore) {
}