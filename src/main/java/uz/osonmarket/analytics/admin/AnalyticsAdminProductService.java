package uz.osonmarket.analytics.admin;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.dto.request.AnalyticsProductReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsProductReportPage;
import uz.osonmarket.analytics.dto.response.AnalyticsImageReportPage;
import uz.osonmarket.analytics.enums.AnalyticsAdminAction;
import uz.osonmarket.analytics.repository.AnalyticsAdminProductRepository;
import uz.osonmarket.analytics.repository.AnalyticsAdminImageRepository;
import uz.osonmarket.analytics.security.AnalyticsAdminAccessService;
import uz.osonmarket.analytics.security.AnalyticsAdminSubjectAccess;
import uz.osonmarket.analytics.validation.AnalyticsProductReportValidator;

@Service
public class AnalyticsAdminProductService {

    private final AnalyticsAdminProductRepository products;
    private final AnalyticsAdminImageRepository images;
    private final AnalyticsAdminAccessService access;
    private final AnalyticsAdminSubjectAccess subjectAccess;
    private final AnalyticsProductReportValidator validator;

    public AnalyticsAdminProductService(
            AnalyticsAdminProductRepository products,
            AnalyticsAdminImageRepository images,
            AnalyticsAdminAccessService access,
            AnalyticsAdminSubjectAccess subjectAccess,
            AnalyticsProductReportValidator validator) {

        this.products = products;
        this.images = images;
        this.access = access;
        this.subjectAccess = subjectAccess;
        this.validator = validator;
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsProductReportPage products(
            Jwt jwt,
            AnalyticsProductReportRequest request) {

        authorize(jwt, request, false);

        validator.validate(request, false);

        var rows = products.find(request);

        return new AnalyticsProductReportPage(
            List.copyOf(rows.subList(
                0, Math.min(rows.size(), request.size()))),
            request.page(),
            request.size(),
            rows.size() > request.size()
        );
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsImageReportPage images(
            Jwt jwt,
            AnalyticsProductReportRequest request) {

        authorize(jwt, request, true);

        validator.validate(request, true);

        var rows = images.find(request);

        return new AnalyticsImageReportPage(
            List.copyOf(rows.subList(
                0, Math.min(rows.size(), request.size()))),
            request.page(),
            request.size(),
            rows.size() > request.size()
        );
    }

    private void authorize(
            Jwt jwt,
            AnalyticsProductReportRequest request,
            boolean imageReport) {

        if (request != null
                && request.subjectId() != null) {

            subjectAccess.requireAccess(
                jwt,
                request.subjectId(),
                imageReport
                    ? AnalyticsAdminAction.SUBJECT_IMAGE_HISTORY_VIEWED
                    : AnalyticsAdminAction.SUBJECT_PRODUCT_HISTORY_VIEWED
            );

        } else {

            access.requireAccess(
                jwt,
                null,
                imageReport
                    ? AnalyticsAdminAction.IMAGE_STATISTICS_VIEWED
                    : AnalyticsAdminAction.PRODUCT_STATISTICS_VIEWED
            );
        }
    }
}