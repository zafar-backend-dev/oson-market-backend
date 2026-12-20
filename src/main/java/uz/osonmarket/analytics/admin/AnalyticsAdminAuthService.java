package uz.osonmarket.analytics.admin;

import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.enums.AnalyticsAdminAction;
import uz.osonmarket.analytics.repository.AnalyticsAdminAuthRepository;
import uz.osonmarket.analytics.dto.request.AnalyticsAuthReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsAuthReportPage;

import uz.osonmarket.analytics.security.AnalyticsAdminAccessService;
import uz.osonmarket.analytics.validation.AnalyticsAdminPeriodValidator;
import uz.osonmarket.analytics.validation.AnalyticsAdminPaginationValidator;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;

@Service
public class AnalyticsAdminAuthService {

    private final AnalyticsAdminAccessService access;
    private final AnalyticsAdminPeriodValidator periods;
    private final AnalyticsAdminPaginationValidator pagination;
    private final AnalyticsAdminAuthRepository authentication;

    private final boolean serverEventsConfigured;

    public AnalyticsAdminAuthService(
            AnalyticsAdminAccessService access,
            AnalyticsAdminPeriodValidator periods,
            AnalyticsAdminPaginationValidator pagination,
            AnalyticsAdminAuthRepository authentication,
            @Value("${app.analytics.server-events.enabled:false}")
            boolean serverEventsConfigured) {

        this.access = access;
        this.periods = periods;
        this.pagination = pagination;
        this.authentication = authentication;
        this.serverEventsConfigured = serverEventsConfigured;
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsAuthReportPage report(
            Jwt jwt,
            AnalyticsAuthReportRequest request) {

        access.requireAccess(
            jwt,
            null,
            AnalyticsAdminAction.AUTH_STATISTICS_VIEWED
        );

        if (request == null) {
            throw new AnalyticsValidationException(
                "AUTH_REPORT_REQUIRED");
        }

        periods.validate(request.from(), request.to());
        pagination.validate(request.page(), request.size());

        if (request.channel() != null
                && !Set.of("WEB", "APP", "IOS")
                    .contains(request.channel())) {

            throw new AnalyticsValidationException(
                "INVALID_ANALYTICS_CHANNEL");
        }

        var summary = authentication.summary(request);
        var channels = authentication.channels(request);
        var daily = authentication.daily(request);

        boolean available = authentication.serverEventsAvailable();

        return new AnalyticsAuthReportPage(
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