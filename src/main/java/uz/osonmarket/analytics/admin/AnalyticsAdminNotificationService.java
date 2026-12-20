package uz.osonmarket.analytics.admin;

import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.dto.request.AnalyticsNotificationReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsNotificationReportPage;
import uz.osonmarket.analytics.enums.AnalyticsAdminAction;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;
import uz.osonmarket.analytics.repository.AnalyticsAdminNotificationRepository;
import uz.osonmarket.analytics.security.AnalyticsAdminAccessService;
import uz.osonmarket.analytics.validation.AnalyticsAdminPeriodValidator;
import uz.osonmarket.analytics.validation.AnalyticsAdminPaginationValidator;

@Service
public class AnalyticsAdminNotificationService {

    private static final Set<String> CHANNELS =
        Set.of("WEB", "APP", "IOS");

    private final AnalyticsAdminNotificationRepository repository;
    private final AnalyticsAdminAccessService access;
    private final AnalyticsAdminPeriodValidator periods;
    private final AnalyticsAdminPaginationValidator pagination;

    public AnalyticsAdminNotificationService(
            AnalyticsAdminNotificationRepository repository,
            AnalyticsAdminAccessService access,
            AnalyticsAdminPeriodValidator periods,
            AnalyticsAdminPaginationValidator pagination) {

        this.repository = repository;
        this.access = access;
        this.periods = periods;
        this.pagination = pagination;
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsNotificationReportPage report(
            Jwt jwt,
            AnalyticsNotificationReportRequest request) {

        access.requireAccess(
            jwt,
            null,
            AnalyticsAdminAction.NOTIFICATION_STATISTICS_VIEWED
        );

        if (request == null) {
            throw new AnalyticsValidationException(
                "NOTIFICATION_REPORT_REQUIRED");
        }

        periods.validate(request.from(), request.to());

        if (request.page() == null || request.size() == null) {
            throw new AnalyticsValidationException(
                "NOTIFICATION_PAGINATION_REQUIRED");
        }

        pagination.validate(request.page(), request.size());

        if (request.channel() != null
                && !CHANNELS.contains(request.channel())) {
            throw new AnalyticsValidationException(
                "INVALID_ANALYTICS_CHANNEL");
        }

        var summary = repository.summary(request);
        var channels = repository.channels(request);
        var daily = repository.daily(request);

        return new AnalyticsNotificationReportPage(
            summary,
            List.copyOf(channels),
            List.copyOf(daily.subList(
                0, Math.min(daily.size(), request.size())
            )),
            request.page(),
            request.size(),
            daily.size() > request.size(),
            "Asia/Tashkent"
        );
    }
}