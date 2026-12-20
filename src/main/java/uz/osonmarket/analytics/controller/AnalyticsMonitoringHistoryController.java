package uz.osonmarket.analytics.controller;

import java.util.UUID;
import java.time.OffsetDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.repository.AnalyticsMonitoringHistoryRepository;
import uz.osonmarket.analytics.security.AnalyticsAdminSubjectAccess;
import uz.osonmarket.analytics.enums.AnalyticsAdminAction;

@RestController
@RequestMapping("/api/admin/analytics/monitoring")
public class AnalyticsMonitoringHistoryController {

    private final AnalyticsMonitoringHistoryRepository history;
    private final AnalyticsAdminSubjectAccess access;

    public AnalyticsMonitoringHistoryController(
            AnalyticsMonitoringHistoryRepository history,
            AnalyticsAdminSubjectAccess access) {

        this.history = history;
        this.access = access;
    }

    @GetMapping("/users/{userId}/history")
    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsMonitoringHistoryRepository.HistoryPage history(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false)
                OffsetDateTime cursorTime,
            @RequestParam(required = false)
                UUID cursorEventId) {

        UUID subjectId = access.resolveUser(jwt, userId);

        access.requireAccess(
            jwt,
            subjectId,
            AnalyticsAdminAction.SUBJECT_TIMELINE_VIEWED
        );

        if (size < 1 || size > 100) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "INVALID_ANALYTICS_PAGE_SIZE"
            );
        }

        if ((cursorTime == null) != (cursorEventId == null)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "INVALID_ANALYTICS_CURSOR"
            );
        }

        return history.find(
            userId,
            size,
            cursorTime,
            cursorEventId
        );
    }
}