package uz.osonmarket.analytics.tracking;

import uz.osonmarket.analytics.enums.AnalyticsInsertResult;
import uz.osonmarket.analytics.exception.AnalyticsConflictException;
import java.util.UUID;
import uz.osonmarket.analytics.security.AnalyticsRateLimiter;
import uz.osonmarket.analytics.enums.AnalyticsRateScope;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.dto.request.AnalyticsBatchRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsBatchResponse;
import uz.osonmarket.analytics.repository.AnalyticsEventRepository;
import uz.osonmarket.analytics.repository.AnalyticsEventTypeRepository;
import uz.osonmarket.analytics.session.AnalyticsSessionService;
import uz.osonmarket.analytics.validation.AnalyticsBatchValidator;
import uz.osonmarket.analytics.validation.AnalyticsCatalogValidator;
import uz.osonmarket.analytics.validation.AnalyticsRegistryValidator;
import uz.osonmarket.analytics.search.AnalyticsSearchEventValidator;
import uz.osonmarket.analytics.search.AnalyticsSearchCorrelationService;
import uz.osonmarket.analytics.search.AnalyticsSearchResultValidator;
import uz.osonmarket.analytics.catalog.product.AnalyticsProductSnapshotService;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;
import uz.osonmarket.analytics.validation.AnalyticsAdvertisementValidator;

@Service
public class AnalyticsEventIngestionService {

    private final AnalyticsEventRepository events;
    private final AnalyticsEventTypeRepository eventTypes;
    private final AnalyticsSessionService sessions;
    private final AnalyticsBatchValidator validator;
    private final AnalyticsCatalogValidator catalogValidator;
    private final AnalyticsRegistryValidator registryValidator;
    private final AnalyticsSearchEventValidator searchValidator;
    private final AnalyticsSearchCorrelationService searchCorrelation;
    private final AnalyticsSearchResultValidator searchResultValidator;
    private final AnalyticsProductSnapshotService productSnapshots;
    private final AnalyticsDeduplicationService deduplication;
    private final AnalyticsRateLimiter rateLimiter;
    private final AnalyticsAdvertisementValidator advertisementValidator;

    public AnalyticsEventIngestionService(
            AnalyticsEventRepository events,
            AnalyticsEventTypeRepository eventTypes,
            AnalyticsSessionService sessions,
            AnalyticsBatchValidator validator,
            AnalyticsCatalogValidator catalogValidator,
            AnalyticsRegistryValidator registryValidator,
            AnalyticsSearchEventValidator searchValidator,
            AnalyticsSearchCorrelationService searchCorrelation,
            AnalyticsSearchResultValidator searchResultValidator,
            AnalyticsProductSnapshotService productSnapshots,
            AnalyticsDeduplicationService deduplication,
            AnalyticsRateLimiter rateLimiter,
            AnalyticsAdvertisementValidator advertisementValidator) {

        this.events = events;
        this.eventTypes = eventTypes;
        this.sessions = sessions;
        this.validator = validator;
        this.catalogValidator = catalogValidator;
        this.registryValidator = registryValidator;
        this.searchValidator = searchValidator;
        this.searchCorrelation = searchCorrelation;
        this.searchResultValidator = searchResultValidator;
        this.productSnapshots = productSnapshots;
        this.deduplication = deduplication;
        this.rateLimiter = rateLimiter;
        this.advertisementValidator = advertisementValidator;
    }

    @Transactional
    public AnalyticsBatchResponse ingest(
            UUID subjectId,
            AnalyticsBatchRequest request) {

        if (subjectId == null
                || request == null
                || request.sessionId() == null) {

            throw new AnalyticsValidationException(
                    "INVALID_ANALYTICS_REQUEST");
        }

        rateLimiter.requireAllowed(
                subjectId,
                AnalyticsRateScope.EVENT_BATCH);

        sessions.requireActive(
                request.sessionId(),
                subjectId);

        validator.validate(
                request,
                eventTypes.findEnabledCodes());

        advertisementValidator.validate(
                subjectId,
                request.sessionId(),
                request.events());

        registryValidator.validate(request.events());

        searchValidator.validate(request.events());

        catalogValidator.validate(request.events());

        searchCorrelation.prepare(
                request.sessionId(),
                request.events());

        searchResultValidator.validate(
                request.sessionId(),
                request.events());

        int[] results = events.insertBatch(
                request.sessionId(),
                request.events());

        int accepted = 0;
        int duplicates = 0;

        if (results.length != request.events().size()) {
            throw new IllegalStateException(
                "Incomplete analytics batch result");
        }

        for (int i = 0; i < results.length; i++) {

            AnalyticsInsertResult result =
                deduplication.classify(
                    request.sessionId(),
                    request.events().get(i),
                    results[i]);

            switch (result) {
                case ACCEPTED -> {
                    searchCorrelation.applyAcceptedEvent(
                        request.sessionId(),
                        request.events().get(i)
                    );
                    productSnapshots.captureForEvent(
                        request.sessionId(),
                        request.events().get(i)
                    );
                    accepted++;
                }
                case DUPLICATE -> duplicates++;
                case CONFLICT ->
                    throw new AnalyticsConflictException();
            }
        }


        sessions.touch(
                request.sessionId(),
                subjectId);

        /* STAGE_3_18_6_17_C */

        if (accepted > 0) {

            org.springframework.transaction.support
                .TransactionSynchronizationManager
                .registerSynchronization(

                    new org.springframework.transaction.support
                        .TransactionSynchronization() {

                        @Override
                        public void afterCommit() {

                            uz.osonmarket.analytics.config
                                .AnalyticsAdminSocket
                                .markMonitoringDirty();
                        }
                    }
                );
        }

        return new AnalyticsBatchResponse(
                request.events().size(),
                accepted,
                duplicates,
                0
        );
    }
}