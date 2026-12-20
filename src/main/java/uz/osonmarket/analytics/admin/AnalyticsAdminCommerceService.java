package uz.osonmarket.analytics.admin;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.dto.request.AnalyticsCommerceReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsCommerceOverviewResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsCommerceStageResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsCommerceProductPage;
import uz.osonmarket.analytics.enums.AnalyticsAdminAction;
import uz.osonmarket.analytics.repository.AnalyticsAdminCommerceRepository;
import uz.osonmarket.analytics.security.AnalyticsAdminAccessService;
import uz.osonmarket.analytics.security.AnalyticsAdminSubjectAccess;
import uz.osonmarket.analytics.validation.AnalyticsCommerceReportValidator;

@Service
public class AnalyticsAdminCommerceService {

    private final AnalyticsAdminCommerceRepository commerce;
    private final AnalyticsAdminAccessService access;
    private final AnalyticsAdminSubjectAccess subjectAccess;
    private final AnalyticsCommerceReportValidator validator;

    public AnalyticsAdminCommerceService(
            AnalyticsAdminCommerceRepository commerce,
            AnalyticsAdminAccessService access,
            AnalyticsAdminSubjectAccess subjectAccess,
            AnalyticsCommerceReportValidator validator) {

        this.commerce = commerce;
        this.access = access;
        this.subjectAccess = subjectAccess;
        this.validator = validator;
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsCommerceOverviewResponse overview(
            Jwt jwt,
            AnalyticsCommerceReportRequest request) {

        authorize(jwt, request);

        List<AnalyticsCommerceStageResponse> stages =
            commerce.stages(request);

        Map<String, Long> counts = new HashMap<>();

        for (var stage : stages) {

            counts.put(
                stage.eventType(),
                stage.eventCount());
        }

        return new AnalyticsCommerceOverviewResponse(
            request.from(),
            request.to(),
            count(counts, "PRODUCT_OPENED"),
            count(counts, "FAVORITE_ADDED"),
            count(counts, "FAVORITE_REMOVED"),
            count(counts, "CART_OPENED"),
            count(counts, "CART_ITEM_ADDED"),
            count(counts, "CART_ITEM_REMOVED"),
            count(counts, "CART_QUANTITY_CHANGED"),
            count(counts, "CART_ABANDONED"),
            count(counts, "CHECKOUT_STARTED"),
            count(counts, "CHECKOUT_ABANDONED"),
            count(counts, "ORDER_CREATED"),
            count(counts, "ORDER_CANCELLED"),
            count(counts, "ORDER_COMPLETED"),
            count(counts, "PAYMENT_STARTED"),
            count(counts, "PAYMENT_SUCCEEDED"),
            count(counts, "PAYMENT_FAILED"),
            count(counts, "PAYMENT_CANCELLED"),
            List.copyOf(stages)
        );
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsCommerceProductPage products(
            Jwt jwt,
            AnalyticsCommerceReportRequest request) {

        authorize(jwt, request);

        var rows = commerce.products(request);

        return new AnalyticsCommerceProductPage(
            List.copyOf(rows.subList(
                0,
                Math.min(rows.size(), request.size())
            )),
            request.page(),
            request.size(),
            rows.size() > request.size()
        );
    }

    private void authorize(
            Jwt jwt,
            AnalyticsCommerceReportRequest request) {

        if (request != null
                && request.subjectId() != null) {

            subjectAccess.requireAccess(
                jwt,
                request.subjectId(),
                AnalyticsAdminAction.COMMERCE_STATISTICS_VIEWED
            );

        } else {

            access.requireAccess(
                jwt,
                null,
                AnalyticsAdminAction.COMMERCE_STATISTICS_VIEWED
            );
        }

        validator.validate(request);
    }

    private long count(
            Map<String, Long> counts,
            String eventType) {

        return counts.getOrDefault(eventType, 0L);
    }
}