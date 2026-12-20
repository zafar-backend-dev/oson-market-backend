package uz.osonmarket.analytics.admin;

import java.util.UUID;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.dto.request.AnalyticsSearchReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsSearchStatisticsResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsSearchHistoryResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsSearchKeywordStatisticsResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsSearchProductClickResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsSearchReportPage;
import uz.osonmarket.analytics.enums.AnalyticsAdminAction;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;
import uz.osonmarket.analytics.repository.AnalyticsAdminSearchRepository;
import uz.osonmarket.analytics.security.AnalyticsAdminAccessService;
import uz.osonmarket.analytics.security.AnalyticsAdminSubjectAccess;
import uz.osonmarket.analytics.validation.AnalyticsSearchReportValidator;

@Service
public class AnalyticsAdminSearchService {

    private final AnalyticsAdminSearchRepository searches;
    private final AnalyticsAdminAccessService access;
    private final AnalyticsAdminSubjectAccess subjectAccess;
    private final AnalyticsSearchReportValidator validator;

    public AnalyticsAdminSearchService(
            AnalyticsAdminSearchRepository searches,
            AnalyticsAdminAccessService access,
            AnalyticsAdminSubjectAccess subjectAccess,
            AnalyticsSearchReportValidator validator) {

        this.searches = searches;
        this.access = access;
        this.subjectAccess = subjectAccess;
        this.validator = validator;
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsSearchStatisticsResponse overview(
            Jwt jwt,
            AnalyticsSearchReportRequest request) {

        authorize(jwt, request, false);

        return searches.overview(request);
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsSearchReportPage<AnalyticsSearchHistoryResponse> history(
            Jwt jwt,
            AnalyticsSearchReportRequest request) {

        authorize(jwt, request, true);

        return page(
            searches.history(request),
            request);
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsSearchReportPage<AnalyticsSearchKeywordStatisticsResponse> keywords(
            Jwt jwt,
            AnalyticsSearchReportRequest request) {

        authorize(jwt, request, false);

        return page(
            searches.keywords(request),
            request);
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsSearchReportPage<AnalyticsSearchProductClickResponse> clicks(
            Jwt jwt,
            AnalyticsSearchReportRequest request,
            UUID searchId) {

        authorize(jwt, request, true);

        if (searchId == null) {

            throw new AnalyticsValidationException(
                "SEARCH_ID_REQUIRED");
        }

        return page(
            searches.clicks(request, searchId),
            request);
    }

    private void authorize(
            Jwt jwt,
            AnalyticsSearchReportRequest request,
            boolean individualRequired) {

        if (request != null
                && request.subjectId() != null) {

            subjectAccess.requireAccess(
                jwt,
                request.subjectId(),
                AnalyticsAdminAction.SUBJECT_SEARCH_HISTORY_VIEWED
            );

        } else {

            access.requireAccess(
                jwt,
                null,
                AnalyticsAdminAction.SEARCH_STATISTICS_VIEWED
            );
        }

        validator.validate(request);

        if (individualRequired
                && request.subjectId() == null) {

            throw new AnalyticsValidationException(
                "ANALYTICS_SUBJECT_REQUIRED");
        }
    }

    private <T> AnalyticsSearchReportPage<T> page(
            List<T> rows,
            AnalyticsSearchReportRequest request) {

        return new AnalyticsSearchReportPage<>(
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