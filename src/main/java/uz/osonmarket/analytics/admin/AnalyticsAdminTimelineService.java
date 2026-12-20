package uz.osonmarket.analytics.admin;

import java.util.UUID;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.dto.request.AnalyticsTimelineRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsTimelineCursor;
import uz.osonmarket.analytics.dto.response.AnalyticsTimelinePageResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsTimelineEventResponse;
import uz.osonmarket.analytics.enums.AnalyticsAdminAction;
import uz.osonmarket.analytics.repository.AnalyticsAdminTimelineRepository;
import uz.osonmarket.analytics.security.AnalyticsAdminSubjectAccess;
import uz.osonmarket.analytics.validation.AnalyticsTimelineValidator;

@Service
public class AnalyticsAdminTimelineService {

    private final AnalyticsAdminTimelineRepository timeline;
    private final AnalyticsAdminSubjectAccess access;
    private final AnalyticsTimelineValidator validator;

    public AnalyticsAdminTimelineService(
            AnalyticsAdminTimelineRepository timeline,
            AnalyticsAdminSubjectAccess access,
            AnalyticsTimelineValidator validator) {

        this.timeline = timeline;
        this.access = access;
        this.validator = validator;
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsTimelinePageResponse find(
            Jwt jwt,
            UUID subjectId,
            AnalyticsTimelineRequest request) {

        access.requireAccess(
            jwt,
            subjectId,
            AnalyticsAdminAction.SUBJECT_TIMELINE_VIEWED);

        validator.validate(request);

        var rows = timeline.find(
            subjectId, request);

        boolean hasMore =
            rows.size() > request.size();

        List<AnalyticsTimelineEventResponse> events =
            List.copyOf(rows.subList(
                0,
                Math.min(
                    rows.size(),
                    request.size())
            ));

        AnalyticsTimelineCursor cursor = null;

        if (hasMore && !events.isEmpty()) {

            var last = events.get(events.size() - 1);

            cursor = new AnalyticsTimelineCursor(
                last.occurredAt(),
                last.eventId());
        }

        return new AnalyticsTimelinePageResponse(
            subjectId,
            request.from(),
            request.to(),
            events,
            hasMore,
            cursor
        );
    }
}