package uz.osonmarket.analytics.validation;

import java.util.Set;

import org.springframework.stereotype.Component;

import uz.osonmarket.analytics.dto.request.AnalyticsProductReportRequest;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;

@Component
public class AnalyticsProductReportValidator {

    private final AnalyticsAdminPeriodValidator periods;
    private final AnalyticsAdminPaginationValidator pagination;

    public AnalyticsProductReportValidator(
            AnalyticsAdminPeriodValidator periods,
            AnalyticsAdminPaginationValidator pagination) {

        this.periods = periods;
        this.pagination = pagination;
    }

    public void validate(
            AnalyticsProductReportRequest request,
            boolean imageReport) {

        if (request == null) {
            throw new AnalyticsValidationException(
                "PRODUCT_REPORT_REQUIRED");
        }

        periods.validate(
            request.from(),
            request.to());

        pagination.validate(
            request.page(),
            request.size());

        if (request.channel() != null
                && !Set.of("WEB", "APP", "IOS")
                    .contains(request.channel())) {

            throw new AnalyticsValidationException(
                "INVALID_ANALYTICS_CHANNEL");
        }

        if (imageReport && request.productId() == null) {

            throw new AnalyticsValidationException(
                "PRODUCT_ID_REQUIRED");
        }
    }
}