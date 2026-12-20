package uz.osonmarket.analytics.admin;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.dto.request.AnalyticsPlatformReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsPlatformStatisticsResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsSessionStatisticsResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsScreenStatisticsResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsPlatformReportPage;
import uz.osonmarket.analytics.enums.AnalyticsAdminAction;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;
import uz.osonmarket.analytics.repository.AnalyticsAdminPlatformRepository;
import uz.osonmarket.analytics.security.AnalyticsAdminAccessService;
import uz.osonmarket.analytics.security.AnalyticsAdminSubjectAccess;
import uz.osonmarket.analytics.validation.AnalyticsPlatformReportValidator;

@Service
public class AnalyticsAdminPlatformService {

    private final AnalyticsAdminPlatformRepository repository;
    private final AnalyticsAdminAccessService access;
    private final AnalyticsAdminSubjectAccess subjectAccess;
    private final AnalyticsPlatformReportValidator validator;

    public AnalyticsAdminPlatformService(
            AnalyticsAdminPlatformRepository repository,
            AnalyticsAdminAccessService access,
            AnalyticsAdminSubjectAccess subjectAccess,
            AnalyticsPlatformReportValidator validator) {

        this.repository = repository;
        this.access = access;
        this.subjectAccess = subjectAccess;
        this.validator = validator;
    }

    @Transactional(readOnly = true, timeout = 15)
    public List<AnalyticsPlatformStatisticsResponse> platforms(
            Jwt jwt,
            AnalyticsPlatformReportRequest request) {

        authorize(jwt, request, false);

        return repository.platforms(request);
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsPlatformReportPage<AnalyticsSessionStatisticsResponse> sessions(
            Jwt jwt,
            AnalyticsPlatformReportRequest request) {

        authorize(jwt, request, true);

        return page(repository.sessions(request), request);
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsPlatformReportPage<AnalyticsScreenStatisticsResponse> screens(
            Jwt jwt,
            AnalyticsPlatformReportRequest request) {

        authorize(jwt, request, false);

        return page(repository.screens(request), request);
    }

    private void authorize(
            Jwt jwt,
            AnalyticsPlatformReportRequest request,
            boolean individualRequired) {

        if (request != null && request.subjectId() != null) {

            subjectAccess.requireAccess(
                jwt,
                request.subjectId(),
                AnalyticsAdminAction.SUBJECT_TIMELINE_VIEWED
            );

        } else {

            access.requireAccess(
                jwt,
                null,
                AnalyticsAdminAction.PLATFORM_STATISTICS_VIEWED
            );
        }

        validator.validate(request);

        if (individualRequired && request.subjectId() == null) {

            throw new AnalyticsValidationException(
                "ANALYTICS_SUBJECT_REQUIRED");
        }
    }

    private <T> AnalyticsPlatformReportPage<T> page(
            List<T> rows,
            AnalyticsPlatformReportRequest request) {

        return new AnalyticsPlatformReportPage<>(
            List.copyOf(rows.subList(
                0, Math.min(rows.size(), request.size())
            )),
            request.page(),
            request.size(),
            rows.size() > request.size()
        );
    }
}