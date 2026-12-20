package uz.osonmarket.analytics.validation;

import org.springframework.stereotype.Component;

import uz.osonmarket.analytics.dto.request.AnalyticsConsentRequest;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;

@Component
public class AnalyticsConsentValidator {

    public static final int CURRENT_POLICY_VERSION = 1;

    public void validate(AnalyticsConsentRequest request) {

        if (request == null
                || request.policyVersion()
                    != CURRENT_POLICY_VERSION) {

            throw new AnalyticsValidationException(
                    "INVALID_CONSENT_POLICY");
        }

        if (request.personalizationAllowed()
                && !request.analyticsAllowed()) {

            throw new AnalyticsValidationException(
                    "ANALYTICS_CONSENT_REQUIRED");
        }
    }
}