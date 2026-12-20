package uz.osonmarket.analytics.search;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Component;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.analytics.identity.AnalyticsIdentityService;
import uz.osonmarket.catalog.customer.tree.CatalogSearchService;

@Component
public class AnalyticsCatalogSearchBridge {

    private static final Logger log =
        LoggerFactory.getLogger(
            AnalyticsCatalogSearchBridge.class);

    private final AnalyticsIdentityService identity;
    private final AnalyticsServerSearchService analytics;

    public AnalyticsCatalogSearchBridge(
            AnalyticsIdentityService identity,
            AnalyticsServerSearchService analytics) {

        this.identity = identity;
        this.analytics = analytics;
    }

    public void record(
            Jwt jwt,
            String sessionHeader,
            String searchHeader,
            String query,
            int page,
            int size,
            CatalogSearchService.Page response) {

        if (jwt == null
                || sessionHeader == null
                || searchHeader == null) {
            return;
        }

        try {

            UUID sessionId =
                    UUID.fromString(sessionHeader);

            UUID searchId =
                    UUID.fromString(searchHeader);

            var subject = identity.resolve(jwt);

            analytics.record(
                    subject.id(),
                    sessionId,
                    searchId,
                    query,
                    page,
                    size,
                    response);

        } catch (RuntimeException ex) {

            // Analytics must not break catalog search.
            // Never log query text or customer credentials.

            log.debug(
                "Search analytics skipped: {}",
                ex.getClass().getSimpleName());
        }
    }
}