package uz.osonmarket.analytics.security;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.analytics.enums.AnalyticsAdminAction;
import uz.osonmarket.analytics.audit.AnalyticsAdminAuditService;
import uz.osonmarket.analytics.repository.AnalyticsAdminSubjectRepository;

@Component
public class AnalyticsAdminSubjectAccess {

    private final AnalyticsAdminAuthorization authorization;
    private final AnalyticsAdminSubjectRepository subjects;
    private final AnalyticsAdminAuditService audit;

    public AnalyticsAdminSubjectAccess(
            AnalyticsAdminAuthorization authorization,
            AnalyticsAdminSubjectRepository subjects,
            AnalyticsAdminAuditService audit) {

        this.authorization = authorization;
        this.subjects = subjects;
        this.audit = audit;
    }

    public UUID requireAccess(
            Jwt jwt,
            UUID subjectId,
            AnalyticsAdminAction action) {

        UUID adminId = authorization.requireAdmin(jwt);

        if (subjectId == null
                || !subjects.exists(subjectId)) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "ANALYTICS_SUBJECT_NOT_FOUND");
        }

        audit.record(
            adminId,
            subjectId,
            action);

        return adminId;
    }

    public UUID resolveUser(
            Jwt jwt,
            UUID userId) {

        authorization.requireAdmin(jwt);

        return subjects.findSubjectId(userId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "ANALYTICS_SUBJECT_NOT_FOUND"));
    }
}