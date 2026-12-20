package uz.osonmarket.analytics.audit;

import java.util.UUID;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import uz.osonmarket.analytics.enums.AnalyticsAdminAction;
import uz.osonmarket.analytics.repository.AnalyticsAdminAuditRepository;

@Service
public class AnalyticsAdminAuditService {

    private final AnalyticsAdminAuditRepository audit;

    public AnalyticsAdminAuditService(
            AnalyticsAdminAuditRepository audit) {

        this.audit = audit;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(
            UUID adminUserId,
            UUID subjectId,
            AnalyticsAdminAction action) {

        Objects.requireNonNull(adminUserId);
        Objects.requireNonNull(action);

        audit.record(
            adminUserId,
            subjectId,
            action);
    }
}