package uz.osonmarket.analytics.search;

import java.util.UUID;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import uz.osonmarket.analytics.repository.AnalyticsSearchRepository;
import uz.osonmarket.analytics.repository.AnalyticsSearchResultRepository;
import uz.osonmarket.analytics.repository.AnalyticsProductSnapshotRepository;
import uz.osonmarket.analytics.session.AnalyticsSessionService;
import uz.osonmarket.analytics.security.AnalyticsRateLimiter;
import uz.osonmarket.analytics.enums.AnalyticsRateScope;
import uz.osonmarket.analytics.enums.AnalyticsSearchStatus;
import uz.osonmarket.analytics.exception.AnalyticsConflictException;
import uz.osonmarket.catalog.customer.tree.CatalogSearchService;

@Service
public class AnalyticsServerSearchService {

    private final AnalyticsSessionService sessions;
    private final AnalyticsSearchRepository searches;
    private final AnalyticsSearchResultRepository results;
    private final AnalyticsProductSnapshotRepository snapshots;
    private final AnalyticsSearchKeywordService keywords;
    private final AnalyticsRateLimiter rateLimiter;

    public AnalyticsServerSearchService(
            AnalyticsSessionService sessions,
            AnalyticsSearchRepository searches,
            AnalyticsSearchResultRepository results,
            AnalyticsProductSnapshotRepository snapshots,
            AnalyticsSearchKeywordService keywords,
            AnalyticsRateLimiter rateLimiter) {

        this.sessions = sessions;
        this.searches = searches;
        this.results = results;
        this.snapshots = snapshots;
        this.keywords = keywords;
        this.rateLimiter = rateLimiter;
    }

    @Transactional(
        propagation = Propagation.REQUIRES_NEW,
        timeout = 5
    )
    public void record(
            UUID subjectId,
            UUID sessionId,
            UUID searchId,
            String query,
            int page,
            int size,
            CatalogSearchService.Page response) {

        rateLimiter.requireAllowed(
            subjectId,
            AnalyticsRateScope.EVENT_BATCH);

        sessions.requireActive(
            sessionId, subjectId);

        Instant now = Instant.now();

        if (!searches.initialize(
                searchId,
                sessionId,
                now)) {

            throw new AnalyticsConflictException();
        }

        var search = searches.findOwned(
                searchId,
                sessionId
        ).orElseThrow(
            AnalyticsConflictException::new);

        if (search.status() == AnalyticsSearchStatus.CLEARED
                || search.status()
                    == AnalyticsSearchStatus.ABANDONED) {
            return;
        }

        String keyword = keywords.resolve(query)
                .orElse(null);

        if (search.catalogKeyword() != null
                && !search.catalogKeyword().equals(keyword)) {

            throw new AnalyticsConflictException();
        }

        int limit = Math.max(
                1, Math.min(size, 50));

        int offset = Math.max(
                0, Math.min(page, 200)) * limit;

        int position = offset;

        for (var product : response.products()) {

            position++;

            if (results.matches(
                    searchId,
                    sessionId,
                    position,
                    product.id())) {
                continue;
            }

            UUID imageId = extractImageId(
                    product.imageUrl());

            UUID snapshotId = snapshots.capture(
                    sessionId,
                    product.id(),
                    null,
                    null,
                    imageId,
                    now
            ).orElseThrow(
                AnalyticsConflictException::new);

            results.updateDisplayedPrice(
                    snapshotId,
                    sessionId,
                    product.price());

            if (!results.save(
                    searchId,
                    sessionId,
                    position,
                    product.id(),
                    snapshotId)) {

                throw new AnalyticsConflictException();
            }
        }

        results.updateSearch(
                searchId,
                sessionId,
                keyword,
                results.count(searchId, sessionId));
    }

    private UUID extractImageId(String url) {

        if (url == null) {
            return null;
        }

        int separator = url.lastIndexOf('/');

        if (separator < 0) {
            return null;
        }

        try {
            return UUID.fromString(
                    url.substring(separator + 1));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}