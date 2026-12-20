package uz.osonmarket.analytics.admin;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.dto.response.AnalyticsOverviewResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsEventCountResponse;
import uz.osonmarket.analytics.enums.AnalyticsAdminAction;
import uz.osonmarket.analytics.repository.AnalyticsAdminOverviewRepository;
import uz.osonmarket.analytics.security.AnalyticsAdminAccessService;
import uz.osonmarket.analytics.validation.AnalyticsAdminPeriodValidator;

@Service
public class AnalyticsAdminOverviewService {

    private final AnalyticsAdminOverviewRepository overview;
    private final AnalyticsAdminAccessService access;
    private final AnalyticsAdminPeriodValidator periods;

    public AnalyticsAdminOverviewService(
            AnalyticsAdminOverviewRepository overview,
            AnalyticsAdminAccessService access,
            AnalyticsAdminPeriodValidator periods) {

        this.overview = overview;
        this.access = access;
        this.periods = periods;
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsOverviewResponse overview(
            Jwt jwt,
            Instant from,
            Instant to) {

        access.requireAccess(
            jwt,
            null,
            AnalyticsAdminAction.OVERVIEW_VIEWED);

        periods.validate(from, to);

        return overview.overview(from, to);
    }

    @Transactional(readOnly = true, timeout = 15)
    public List<AnalyticsEventCountResponse> eventCounts(
            Jwt jwt,
            Instant from,
            Instant to) {

        access.requireAccess(
            jwt,
            null,
            AnalyticsAdminAction.EVENT_COUNTS_VIEWED);

        periods.validate(from, to);

        return overview.eventCounts(from, to);
    }
}