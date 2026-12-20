package uz.osonmarket.analytics.search;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import uz.osonmarket.analytics.dto.request.AnalyticsEventRequest;
import uz.osonmarket.analytics.repository.AnalyticsSearchRepository;
import uz.osonmarket.analytics.enums.AnalyticsSearchStatus;
import uz.osonmarket.analytics.exception.AnalyticsConflictException;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;

@Service
public class AnalyticsSearchCorrelationService {

    private final AnalyticsSearchRepository searches;

    public AnalyticsSearchCorrelationService(
            AnalyticsSearchRepository searches) {

        this.searches = searches;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void prepare(
            UUID sessionId,
            List<AnalyticsEventRequest> events) {

        for (var event : events) {

            if (event.searchId() == null) {
                continue;
            }

            if ("SEARCH_STARTED".equals(event.eventType())
                    || "SEARCH_SUBMITTED".equals(
                        event.eventType())) {

                if (!searches.initialize(
                        event.searchId(),
                        sessionId,
                        event.occurredAt())) {

                    throw new AnalyticsConflictException();
                }
            }
        }

        for (var event : events) {

            if (event.searchId() == null) {
                continue;
            }

            if (searches.findOwned(
                    event.searchId(),
                    sessionId).isEmpty()) {

                throw new AnalyticsValidationException(
                        "INVALID_SEARCH_CORRELATION");
            }
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void applyAcceptedEvent(
            UUID sessionId,
            AnalyticsEventRequest event) {

        if (event.searchId() == null) {
            return;
        }

        switch (event.eventType()) {

            case "SEARCH_SUBMITTED" ->
                searches.markSubmitted(
                    event.searchId(),
                    sessionId,
                    event.occurredAt());

            case "SEARCH_CLEARED" ->
                searches.markFinished(
                    event.searchId(),
                    sessionId,
                    AnalyticsSearchStatus.CLEARED,
                    event.occurredAt());

            case "SEARCH_ABANDONED" ->
                searches.markFinished(
                    event.searchId(),
                    sessionId,
                    AnalyticsSearchStatus.ABANDONED,
                    event.occurredAt());

            default -> {
                // Result counts and product positions
                // require server-authoritative integration.
            }
        }
    }
}