package uz.osonmarket.analytics.admin;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import uz.osonmarket.analytics.dto.request.AnalyticsAdvertisementAttributionRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsAdvertisementAttributionPage;
import uz.osonmarket.analytics.enums.AnalyticsAdminAction;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;
import uz.osonmarket.analytics.repository.AnalyticsAdminAdvertisementAttributionRepository;
import uz.osonmarket.analytics.security.AnalyticsAdminAccessService;
import uz.osonmarket.analytics.validation.AnalyticsAdminPeriodValidator;
import uz.osonmarket.analytics.validation.AnalyticsAdminPaginationValidator;

@Service
public class AnalyticsAdminAdvertisementAttributionService {

    private static final Set<String> CHANNELS =
        Set.of("WEB", "APP");

    private static final Set<String> PLACEMENTS = Set.of(
        "HOME_BANNER",
        "BETWEEN_CATEGORIES",
        "BETWEEN_PRODUCTS",
        "PRODUCT_DETAIL",
        "HOME_POPUP",
        "SEARCH_RESULTS"
    );

    private final AnalyticsAdminAdvertisementAttributionRepository repository;
    private final AnalyticsAdminAccessService access;
    private final AnalyticsAdminPeriodValidator periods;
    private final AnalyticsAdminPaginationValidator pagination;
    private final boolean configured;

    public AnalyticsAdminAdvertisementAttributionService(
            AnalyticsAdminAdvertisementAttributionRepository repository,
            AnalyticsAdminAccessService access,
            AnalyticsAdminPeriodValidator periods,
            AnalyticsAdminPaginationValidator pagination,
            @Value("${app.analytics.advertisement-attribution.enabled:false}")
            boolean configured) {

        this.repository = repository;
        this.access = access;
        this.periods = periods;
        this.pagination = pagination;
        this.configured = configured;
    }

    @Transactional(
        readOnly = true,
        timeout = 15,
        isolation = Isolation.REPEATABLE_READ
    )
    public AnalyticsAdvertisementAttributionPage report(
            Jwt jwt,
            AnalyticsAdvertisementAttributionRequest request) {

        access.requireAccess(
            jwt,
            null,
            AnalyticsAdminAction.ADVERTISEMENT_ATTRIBUTION_VIEWED
        );

        if (request == null) {
            throw new AnalyticsValidationException(
                "ADVERTISEMENT_ATTRIBUTION_REPORT_REQUIRED");
        }

        periods.validate(request.from(), request.to());
        pagination.validate(request.page(), request.size());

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

        Instant asOf = Instant.now();

        if (!repository.schemaAvailable()) {
            return new AnalyticsAdvertisementAttributionPage(
                List.of(),
                List.of(),
                0,
                request.page(),
                request.size(),
                false,
                false,
                configured,
                asOf,
                "LAST_VERIFIED_CLICK",
                168,
                "ORDER_CREATED_COHORT_CURRENT_FINANCIAL_STATE",
                null
            );
        }

        var totals = repository.totals(request, asOf);
        var campaigns = repository.campaigns(request, asOf);
        var conversion = repository.conversion(request, asOf);
        long clicks = conversion.verifiedClicks();

        return new AnalyticsAdvertisementAttributionPage(
            totals,
            List.copyOf(campaigns.subList(
                0,
                Math.min(campaigns.size(), request.size())
            )),
            clicks,
            request.page(),
            request.size(),
            campaigns.size() > request.size(),
            true,
            configured,
            asOf,
            "LAST_VERIFIED_CLICK",
            168,
            "ORDER_CREATED_COHORT_CURRENT_FINANCIAL_STATE",
            conversion
        );
    }
}