package uz.osonmarket.analytics.admin;

import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.dto.request.AnalyticsCategoryReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsCategoryReportPage;
import uz.osonmarket.analytics.enums.AnalyticsAdminAction;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;
import uz.osonmarket.analytics.repository.AnalyticsAdminCategoryRepository;
import uz.osonmarket.analytics.security.AnalyticsAdminAccessService;
import uz.osonmarket.analytics.security.AnalyticsAdminSubjectAccess;
import uz.osonmarket.analytics.validation.AnalyticsAdminPeriodValidator;
import uz.osonmarket.analytics.validation.AnalyticsAdminPaginationValidator;

@Service
public class AnalyticsAdminCategoryService {

    private final AnalyticsAdminCategoryRepository categories;
    private final AnalyticsAdminAccessService access;
    private final AnalyticsAdminSubjectAccess subjectAccess;
    private final AnalyticsAdminPeriodValidator periods;
    private final AnalyticsAdminPaginationValidator pagination;

    public AnalyticsAdminCategoryService(
            AnalyticsAdminCategoryRepository categories,
            AnalyticsAdminAccessService access,
            AnalyticsAdminSubjectAccess subjectAccess,
            AnalyticsAdminPeriodValidator periods,
            AnalyticsAdminPaginationValidator pagination) {

        this.categories = categories;
        this.access = access;
        this.subjectAccess = subjectAccess;
        this.periods = periods;
        this.pagination = pagination;
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsCategoryReportPage report(
            Jwt jwt,
            AnalyticsCategoryReportRequest request) {

        if (request != null && request.subjectId() != null) {

            subjectAccess.requireAccess(
                jwt,
                request.subjectId(),
                AnalyticsAdminAction.SUBJECT_PRODUCT_HISTORY_VIEWED
            );

        } else {

            access.requireAccess(
                jwt,
                null,
                AnalyticsAdminAction.CATEGORY_STATISTICS_VIEWED
            );
        }

        if (request == null) {
            throw new AnalyticsValidationException(
                "CATEGORY_REPORT_REQUIRED");
        }

        periods.validate(request.from(), request.to());
        pagination.validate(request.page(), request.size());

        if (request.channel() != null
                && !Set.of("WEB", "APP", "IOS")
                    .contains(request.channel())) {

            throw new AnalyticsValidationException(
                "INVALID_ANALYTICS_CHANNEL");
        }

        var rows = categories.find(request);

        return new AnalyticsCategoryReportPage(
            List.copyOf(rows.subList(
                0,
                Math.min(rows.size(), request.size())
            )),
            request.page(),
            request.size(),
            rows.size() > request.size()
        );
    }
}