package uz.osonmarket.advertising.admin;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import uz.osonmarket.analytics.consent.AnalyticsAdvertisementClickEvents;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import uz.osonmarket.advertising.admin.AdvertisementModel.Channel;
import uz.osonmarket.advertising.admin.AdvertisementVisibilityPolicy.Placement;
import uz.osonmarket.advertising.admin.AdvertisementStorefrontService.Language;

@Service
public class AdvertisementStatisticsService {

    public enum EventType {
        IMPRESSION, CLICK
    }

    public record EventInput(
        UUID eventId,
        UUID impressionId,
        UUID visitorId,
        EventType eventType,
        Channel channel,
        Language language,
        Placement placement
    ) {}

    public record Statistics(
        UUID advertisementId,
        long impressions,
        long uniqueViewers,
        long clicks,
        long uniqueClickers,
        double ctr,
        long webImpressions,
        long appImpressions,
        long webClicks,
        long appClicks
    ) {}

    private final JdbcTemplate db;
    private final AdvertisementRepository advertisements;
    private final AdvertisementDisplaySettingsRepository settings;
    private final AdvertisementVisibilityPolicy policy;
    private final AnalyticsAdvertisementClickEvents analyticsClicks;

    public AdvertisementStatisticsService(
        JdbcTemplate db,
        AdvertisementRepository advertisements,
        AdvertisementDisplaySettingsRepository settings,
        AdvertisementVisibilityPolicy policy,
        AnalyticsAdvertisementClickEvents analyticsClicks
    ) {
        this.db = db;
        this.advertisements = advertisements;
        this.settings = settings;
        this.policy = policy;
        this.analyticsClicks = analyticsClicks;
    }

    @Transactional
    public void record(
        UUID advertisementId,
        UUID userId,
        EventInput input
    ) {
        if (input == null
            || input.eventId() == null
            || input.impressionId() == null
            || input.visitorId() == null
            || input.eventType() == null
            || input.channel() == null
            || input.language() == null
            || input.placement() == null) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST
            );
        }

        if (userId != null && Boolean.TRUE.equals(
            db.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM public.users
                    WHERE id = ? AND role = 'ADMIN'
                )
                """, Boolean.class, userId)
        )) {
            return;
        }

        var ad = advertisements.findById(
            advertisementId
        ).orElse(null);

        var display = settings.findById(
            advertisementId
        ).orElse(null);

        if (!policy.allows(
            ad,
            display,
            input.channel(),
            input.placement(),
            userId,
            Instant.now()
        )) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND
            );
        }

        String visitor = userId == null
            ? "guest:" + input.visitorId()
            : "user:" + userId;

        String audience = display.audienceMode.name();

        if (input.eventType() == EventType.CLICK) {

            if (ad.targetUrl == null
                || ad.targetUrl.isBlank()) {
                return;
            }

            int inserted = db.update("""
                INSERT INTO public.advertisement_statistics_events (
                    event_id, advertisement_id,
                    impression_id, event_type,
                    visitor_key, channel, language,
                    placement, audience_mode
                )
                SELECT ?, advertisement_id,
                       impression_id, 'CLICK',
                       visitor_key, channel, language,
                       placement, audience_mode
                FROM public.advertisement_statistics_events
                WHERE advertisement_id = ?
                  AND impression_id = ?
                  AND event_type = 'IMPRESSION'
                  AND visitor_key = ?
                  AND channel = ?
                  AND language = ?
                  AND placement = ?
                  AND audience_mode = ?
                ON CONFLICT DO NOTHING
                """,
                input.eventId(),
                advertisementId,
                input.impressionId(),
                visitor,
                input.channel().name(),
                input.language().name(),
                input.placement().name(),
                audience
            );

            if (inserted == 1
                    && userId != null
                    && "ALL_USERS".equals(audience)) {

                analyticsClicks.afterCommittedClick(
                    userId,
                    advertisementId,
                    input.impressionId(),
                    input.eventId()
                );
            }

            return;
        }

        db.update("""
            INSERT INTO public.advertisement_statistics_events (
                event_id, advertisement_id,
                impression_id, event_type,
                visitor_key, channel, language,
                placement, audience_mode
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT DO NOTHING
            """,
            input.eventId(),
            advertisementId,
            input.impressionId(),
            input.eventType().name(),
            visitor,
            input.channel().name(),
            input.language().name(),
            input.placement().name(),
            audience
        );
    }

    @Transactional(readOnly = true)
    public Statistics statistics(
        UUID advertisementId,
        boolean test
    ) {
        if (!advertisements.existsById(advertisementId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND
            );
        }

        return db.queryForObject("""
            SELECT
                COUNT(*) FILTER (
                    WHERE event_type = 'IMPRESSION'
                ) AS impressions,

                COUNT(DISTINCT visitor_key) FILTER (
                    WHERE event_type = 'IMPRESSION'
                ) AS unique_viewers,

                COUNT(*) FILTER (
                    WHERE event_type = 'CLICK'
                ) AS clicks,

                COUNT(DISTINCT visitor_key) FILTER (
                    WHERE event_type = 'CLICK'
                ) AS unique_clickers,

                COUNT(*) FILTER (
                    WHERE event_type = 'IMPRESSION'
                      AND channel = 'WEB'
                ) AS web_impressions,

                COUNT(*) FILTER (
                    WHERE event_type = 'IMPRESSION'
                      AND channel = 'APP'
                ) AS app_impressions,

                COUNT(*) FILTER (
                    WHERE event_type = 'CLICK'
                      AND channel = 'WEB'
                ) AS web_clicks,

                COUNT(*) FILTER (
                    WHERE event_type = 'CLICK'
                      AND channel = 'APP'
                ) AS app_clicks

            FROM public.advertisement_statistics_events
            WHERE advertisement_id = ?
              AND audience_mode = ?
            """,
            (rs, row) -> {
                long views = rs.getLong("impressions");
                long clicks = rs.getLong("clicks");

                double ctr = views == 0
                    ? 0
                    : Math.round(
                        clicks * 10000.0 / views
                    ) / 100.0;

                return new Statistics(
                    advertisementId,
                    views,
                    rs.getLong("unique_viewers"),
                    clicks,
                    rs.getLong("unique_clickers"),
                    ctr,
                    rs.getLong("web_impressions"),
                    rs.getLong("app_impressions"),
                    rs.getLong("web_clicks"),
                    rs.getLong("app_clicks")
                );
            },
            advertisementId,
            test ? "TEST_ONLY" : "ALL_USERS"
        );
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> daily(
        UUID advertisementId,
        boolean test
    ) {
        if (!advertisements.existsById(advertisementId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND
            );
        }

        return db.queryForList("""
            SELECT
                CAST(created_at AT TIME ZONE
                    'Asia/Tashkent' AS DATE) AS day,

                COUNT(*) FILTER (
                    WHERE event_type = 'IMPRESSION'
                ) AS impressions,

                COUNT(*) FILTER (
                    WHERE event_type = 'CLICK'
                ) AS clicks

            FROM public.advertisement_statistics_events
            WHERE advertisement_id = ?
              AND audience_mode = ?
              AND created_at >=
                  CURRENT_TIMESTAMP - INTERVAL '30 days'
            GROUP BY 1
            ORDER BY 1
            """,
            advertisementId,
            test ? "TEST_ONLY" : "ALL_USERS"
        );
    }
}