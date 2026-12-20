package uz.osonmarket.analytics.validation;

import org.springframework.stereotype.Component;

import uz.osonmarket.analytics.exception.AnalyticsValidationException;

@Component
public class AnalyticsAdminPaginationValidator {

    public void validate(int page, int size) {

        if (page < 0 || page > 10000) {

            throw new AnalyticsValidationException(
                "INVALID_ANALYTICS_PAGE");
        }

        if (size < 1 || size > 100) {

            throw new AnalyticsValidationException(
                "INVALID_ANALYTICS_PAGE_SIZE");
        }
    }
}