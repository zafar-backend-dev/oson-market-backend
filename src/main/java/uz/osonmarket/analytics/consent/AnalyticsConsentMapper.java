package uz.osonmarket.analytics.consent;

import org.springframework.stereotype.Component;

import uz.osonmarket.analytics.dto.response.AnalyticsConsentResponse;
import uz.osonmarket.analytics.validation.AnalyticsConsentValidator;

@Component
public class AnalyticsConsentMapper {

    public AnalyticsConsentResponse toResponse(
            AnalyticsConsent consent) {

        boolean currentPolicy =
                consent.policyVersion()
                == AnalyticsConsentValidator.CURRENT_POLICY_VERSION;

        return new AnalyticsConsentResponse(
                currentPolicy && consent.analyticsAllowed(),
                currentPolicy && consent.analyticsAllowed()
                    && consent.personalizationAllowed(),
                consent.policyVersion(),
                consent.updatedAt()
        );
    }
}