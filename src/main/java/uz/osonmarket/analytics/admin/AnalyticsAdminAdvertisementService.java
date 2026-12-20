package uz.osonmarket.analytics.admin;

import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.dto.request.AnalyticsAdvertisementReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsAdvertisementReportPage;
import uz.osonmarket.analytics.enums.AnalyticsAdminAction;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;
import uz.osonmarket.analytics.repository.AnalyticsAdminAdvertisementRepository;
import uz.osonmarket.analytics.security.AnalyticsAdminAccessService;
import uz.osonmarket.analytics.validation.AnalyticsAdminPeriodValidator;
import uz.osonmarket.analytics.validation.AnalyticsAdminPaginationValidator;

@Service
public class AnalyticsAdminAdvertisementService {

    private static final Set<String> CHANNELS = Set.of(
        "WEB", "APP"
    );

    private static final Set<String> PLACEMENTS = Set.of(
        "HOME_BANNER",
        "BETWEEN_CATEGORIES",
        "BETWEEN_PRODUCTS",
        "PRODUCT_DETAIL",
        "HOME_POPUP",
        "SEARCH_RESULTS"
    );

    private final AnalyticsAdminAdvertisementRepository ads;
    private final AnalyticsAdminAccessService access;
    private final AnalyticsAdminPeriodValidator periods;
    private final AnalyticsAdminPaginationValidator pagination;
    private final boolean ingestionConfigured;

    public AnalyticsAdminAdvertisementService(
            AnalyticsAdminAdvertisementRepository ads,
            AnalyticsAdminAccessService access,
            AnalyticsAdminPeriodValidator periods,
            AnalyticsAdminPaginationValidator pagination,
            @Value("${app.analytics.advertisement-events.enabled:false}")
            boolean ingestionConfigured) {

        this.ads = ads;
        this.access = access;
        this.periods = periods;
        this.pagination = pagination;
        this.ingestionConfigured = ingestionConfigured;
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsAdvertisementReportPage report(
            Jwt jwt,
            AnalyticsAdvertisementReportRequest request) {

        access.requireAccess(
            jwt,
            null,
            AnalyticsAdminAction.ADVERTISEMENT_STATISTICS_VIEWED
        );

        if (request == null) {
            throw new AnalyticsValidationException(
                "ADVERTISEMENT_REPORT_REQUIRED");
        }

        periods.validate(request.from(), request.to());

        pagination.validate(
            request.page(),
            request.size()
        );

        if (request.channel() != null
                && !CHANNELS.contains(request.channel())) {

            throw new AnalyticsValidationException(
                "INVALID_ANALYTICS_CHANNEL");
        }

        if (request.placement() != null
                && !PLACEMENTS.contains(request.placement())) {

            throw new AnalyticsValidationException(
                "INVALID_ADVERTISEMENT_PLACEMENT");
        }

        if (!ads.schemaAvailable()) {

            return new AnalyticsAdvertisementReportPage(
                null,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                request.page(),
                request.size(),
                false,
                false,
                ingestionConfigured,
                "Asia/Tashkent"
            );
        }

        var summary = ads.summary(request);
        var campaigns = ads.campaigns(request);

        return new AnalyticsAdvertisementReportPage(
            summary,
            List.copyOf(campaigns.subList(
                0,
                Math.min(campaigns.size(), request.size())
            )),
            ads.channels(request),
            ads.placements(request),
            ads.daily(request),
            request.page(),
            request.size(),
            campaigns.size() > request.size(),
            true,
            ingestionConfigured,
            "Asia/Tashkent"
        );
    }
}