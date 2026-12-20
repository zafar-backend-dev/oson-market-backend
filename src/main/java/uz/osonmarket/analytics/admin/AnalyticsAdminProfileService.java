package uz.osonmarket.analytics.admin;

import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.enums.AnalyticsAdminAction;
import uz.osonmarket.analytics.repository.AnalyticsAdminProfileRepository;
import uz.osonmarket.analytics.dto.request.AnalyticsProfileReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsProfileReportPage;

import uz.osonmarket.analytics.security.AnalyticsAdminAccessService;
import uz.osonmarket.analytics.validation.AnalyticsAdminPeriodValidator;
import uz.osonmarket.analytics.validation.AnalyticsAdminPaginationValidator;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;

@Service
public class AnalyticsAdminProfileService {

    private final AnalyticsAdminAccessService access;
    private final AnalyticsAdminPeriodValidator periods;
    private final AnalyticsAdminPaginationValidator pagination;
    private final AnalyticsAdminProfileRepository profiles;

    private final boolean serverEventsConfigured;

    public AnalyticsAdminProfileService(
            AnalyticsAdminAccessService access,
            AnalyticsAdminPeriodValidator periods,
            AnalyticsAdminPaginationValidator pagination,
            AnalyticsAdminProfileRepository profiles,
            @Value("${app.analytics.server-events.enabled:false}")
            boolean serverEventsConfigured) {

        this.access = access;
        this.periods = periods;
        this.pagination = pagination;
        this.profiles = profiles;
        this.serverEventsConfigured = serverEventsConfigured;
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsProfileReportPage report(
            Jwt jwt,
            AnalyticsProfileReportRequest request) {

        access.requireAccess(
            jwt,
            null,
            AnalyticsAdminAction.PROFILE_STATISTICS_VIEWED
        );

        if (request == null) {
            throw new AnalyticsValidationException(
                "PROFILE_REPORT_REQUIRED");
        }

        periods.validate(request.from(), request.to());
        pagination.validate(request.page(), request.size());

        if (request.channel() != null
                && !Set.of("WEB", "APP", "IOS")
                    .contains(request.channel())) {

            throw new AnalyticsValidationException(
                "INVALID_ANALYTICS_CHANNEL");
        }

        var summary = profiles.summary(request);
        var channels = profiles.channels(request);
        var daily = profiles.daily(request);

        boolean available = profiles.serverEventsAvailable();

        return new AnalyticsProfileReportPage(
            summary,
            List.copyOf(channels),
            List.copyOf(daily.subList(
                0,
                Math.min(daily.size(), request.size())
            )),
            request.page(),
            request.size(),
            daily.size() > request.size(),
            available,
            serverEventsConfigured,
            available && request.channel() == null,
            "Asia/Tashkent"
        );
    }
}