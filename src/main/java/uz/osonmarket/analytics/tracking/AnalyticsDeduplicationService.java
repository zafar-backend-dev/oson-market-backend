package uz.osonmarket.analytics.tracking;

import java.util.UUID;

import org.springframework.stereotype.Service;

import uz.osonmarket.analytics.dto.request.AnalyticsEventRequest;
import uz.osonmarket.analytics.enums.AnalyticsInsertResult;
import uz.osonmarket.analytics.repository.AnalyticsEventIntegrityRepository;

@Service
public class AnalyticsDeduplicationService {

    private final AnalyticsEventIntegrityRepository integrity;

    public AnalyticsDeduplicationService(
            AnalyticsEventIntegrityRepository integrity) {

        this.integrity = integrity;
    }

    public AnalyticsInsertResult classify(
            UUID sessionId,
            AnalyticsEventRequest event,
            int affectedRows) {

        if (affectedRows == 1) {
            return AnalyticsInsertResult.ACCEPTED;
        }

        if (affectedRows != 0) {
            throw new IllegalStateException(
                "Unexpected analytics insert result");
        }

        return integrity.isExactDuplicate(
                sessionId, event)
                ? AnalyticsInsertResult.DUPLICATE
                : AnalyticsInsertResult.CONFLICT;
    }
}