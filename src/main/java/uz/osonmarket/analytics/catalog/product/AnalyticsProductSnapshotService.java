package uz.osonmarket.analytics.catalog.product;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import uz.osonmarket.analytics.dto.request.AnalyticsEventRequest;
import uz.osonmarket.analytics.repository.AnalyticsProductSnapshotRepository;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;

@Service
public class AnalyticsProductSnapshotService {

    private final AnalyticsProductSnapshotRepository snapshots;

    public AnalyticsProductSnapshotService(
            AnalyticsProductSnapshotRepository snapshots) {

        this.snapshots = snapshots;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void captureForEvent(
            UUID sessionId,
            AnalyticsEventRequest event) {

        if (event.productId() == null) {
            return;
        }

        UUID snapshotId = snapshots.capture(
                sessionId,
                event.productId(),
                event.categoryId(),
                event.variantId(),
                event.imageId(),
                event.occurredAt()
        ).orElseThrow(() ->
            new AnalyticsValidationException(
                "PRODUCT_SNAPSHOT_UNAVAILABLE"));

        if (!snapshots.attachToEvent(
                sessionId,
                event.eventId(),
                snapshotId)) {

            throw new IllegalStateException(
                    "Analytics snapshot attachment failed");
        }
    }
}