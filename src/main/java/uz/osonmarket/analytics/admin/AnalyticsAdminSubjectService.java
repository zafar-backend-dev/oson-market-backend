package uz.osonmarket.analytics.admin;

import java.util.UUID;
import java.util.List;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import uz.osonmarket.analytics.dto.response.AnalyticsSubjectPageResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsSubjectProfileResponse;
import uz.osonmarket.analytics.enums.AnalyticsAdminAction;
import uz.osonmarket.analytics.repository.AnalyticsAdminSubjectRepository;
import uz.osonmarket.analytics.security.AnalyticsAdminAccessService;
import uz.osonmarket.analytics.security.AnalyticsAdminSubjectAccess;
import uz.osonmarket.analytics.validation.AnalyticsAdminPeriodValidator;
import uz.osonmarket.analytics.validation.AnalyticsAdminPaginationValidator;

@Service
public class AnalyticsAdminSubjectService {

    private final AnalyticsAdminSubjectRepository subjects;
    private final AnalyticsAdminAccessService access;
    private final AnalyticsAdminSubjectAccess subjectAccess;
    private final AnalyticsAdminPeriodValidator periods;
    private final AnalyticsAdminPaginationValidator pagination;

    public AnalyticsAdminSubjectService(
            AnalyticsAdminSubjectRepository subjects,
            AnalyticsAdminAccessService access,
            AnalyticsAdminSubjectAccess subjectAccess,
            AnalyticsAdminPeriodValidator periods,
            AnalyticsAdminPaginationValidator pagination) {

        this.subjects = subjects;
        this.access = access;
        this.subjectAccess = subjectAccess;
        this.periods = periods;
        this.pagination = pagination;
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsSubjectPageResponse list(
            Jwt jwt,
            int page,
            int size) {

        access.requireAccess(
            jwt,
            null,
            AnalyticsAdminAction.SUBJECT_LIST_VIEWED);

        pagination.validate(page, size);

        var rows = subjects.findSubjects(page, size);

        boolean hasMore = rows.size() > size;

        return new AnalyticsSubjectPageResponse(
            List.copyOf(rows.subList(
                0, Math.min(rows.size(), size))),
            page,
            size,
            hasMore
        );
    }

    @Transactional(
        readOnly = true,
        timeout = 15,
        isolation = Isolation.REPEATABLE_READ
    )
    public AnalyticsSubjectProfileResponse profile(
            Jwt jwt,
            UUID subjectId,
            Instant from,
            Instant to) {

        return loadProfile(
            jwt, subjectId, from, to);
    }

    @Transactional(
        readOnly = true,
        timeout = 15,
        isolation = Isolation.REPEATABLE_READ
    )
    public AnalyticsSubjectProfileResponse profileByUser(
            Jwt jwt,
            UUID userId,
            Instant from,
            Instant to) {

        UUID subjectId = subjectAccess.resolveUser(
            jwt, userId);

        return loadProfile(
            jwt, subjectId, from, to);
    }

    private AnalyticsSubjectProfileResponse loadProfile(
            Jwt jwt,
            UUID subjectId,
            Instant from,
            Instant to) {

        subjectAccess.requireAccess(
            jwt,
            subjectId,
            AnalyticsAdminAction.SUBJECT_PROFILE_VIEWED);

        periods.validate(from, to);

        return subjects.profile(
            subjectId, from, to
        ).orElseThrow(() ->
            new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "ANALYTICS_SUBJECT_NOT_FOUND"));
    }
}