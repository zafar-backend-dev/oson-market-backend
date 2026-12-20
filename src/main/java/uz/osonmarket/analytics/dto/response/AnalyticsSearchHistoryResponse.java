package uz.osonmarket.analytics.dto.response;

import java.util.UUID;
import java.time.Instant;

public record AnalyticsSearchHistoryResponse(
        UUID searchId,
        UUID subjectId,
        UUID sessionId,
        String channel,
        String language,
        String catalogKeyword,
        Instant submittedAt,
        Integer resultCount,
        long resultClicks,
        long uniqueClickedProducts,
        boolean cleared,
        boolean abandoned) {
}