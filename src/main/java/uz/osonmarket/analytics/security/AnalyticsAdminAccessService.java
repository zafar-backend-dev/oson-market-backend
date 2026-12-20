package uz.osonmarket.analytics.security;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.analytics.audit.AnalyticsAdminAuditService;
import uz.osonmarket.analytics.enums.AnalyticsAdminAction;

@Service
public class AnalyticsAdminAccessService {

    private final AnalyticsAdminAuthorization authorization;
    private final AnalyticsAdminAuditService audit;

    public AnalyticsAdminAccessService(
            AnalyticsAdminAuthorization authorization,
            AnalyticsAdminAuditService audit) {

        this.authorization = authorization;
        this.audit = audit;
    }

    public UUID requireAccess(
            Jwt jwt,
            UUID subjectId,
            AnalyticsAdminAction action) {

        UUID adminUserId =
            authorization.requireAdmin(jwt);

        audit.record(
            adminUserId,
            subjectId,
            action);

        return adminUserId;
    }
}