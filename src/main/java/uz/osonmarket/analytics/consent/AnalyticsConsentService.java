package uz.osonmarket.analytics.consent;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.repository.AnalyticsConsentRepository;
import uz.osonmarket.analytics.dto.request.AnalyticsConsentRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsConsentResponse;
import uz.osonmarket.analytics.validation.AnalyticsConsentValidator;

@Service
public class AnalyticsConsentService {

    private final AnalyticsConsentRepository repository;
    private final AnalyticsConsentValidator validator;
    private final AnalyticsConsentMapper mapper;

    public AnalyticsConsentService(
            AnalyticsConsentRepository repository,
            AnalyticsConsentValidator validator,
            AnalyticsConsentMapper mapper) {

        this.repository = repository;
        this.validator = validator;
        this.mapper = mapper;
    }

    @Transactional
    public AnalyticsConsentResponse get(UUID subjectId) {

        repository.initialize(
                subjectId,
                AnalyticsConsentValidator.CURRENT_POLICY_VERSION
        );

        return mapper.toResponse(
                repository.find(subjectId).orElseThrow()
        );
    }

    @Transactional
    public AnalyticsConsentResponse update(
            UUID subjectId,
            AnalyticsConsentRequest request) {

        validator.validate(request);

        repository.update(
                subjectId,
                request.analyticsAllowed(),
                request.personalizationAllowed(),
                request.policyVersion()
        );

        if (!request.analyticsAllowed()) {
            repository.deleteAdvertisementAttribution(
                subjectId
            );

            repository.closeActiveSessions(subjectId);
        }

        return mapper.toResponse(
                repository.find(subjectId).orElseThrow()
        );
    }

    @Transactional
    public void revokeAndDelete(UUID subjectId) {

        repository.update(
                subjectId,
                false,
                false,
                AnalyticsConsentValidator.CURRENT_POLICY_VERSION
        );

        repository.deleteBehaviorHistory(subjectId);
    }

    @Transactional(readOnly = true)
    public boolean personalizationAllowed(
            UUID subjectId) {

        return repository.find(subjectId)
                .filter(consent ->
                    consent.policyVersion()
                    == AnalyticsConsentValidator.CURRENT_POLICY_VERSION)
                .filter(AnalyticsConsent::analyticsAllowed)
                .map(AnalyticsConsent::personalizationAllowed)
                .orElse(false);
    }
}