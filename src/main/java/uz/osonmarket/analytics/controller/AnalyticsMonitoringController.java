package uz.osonmarket.analytics.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.repository.AnalyticsMonitoringRepository;
import uz.osonmarket.analytics.security.AnalyticsAdminAccessService;
import uz.osonmarket.analytics.enums.AnalyticsAdminAction;
import uz.osonmarket.analytics.validation.AnalyticsAdminPaginationValidator;

@RestController
@RequestMapping("/api/admin/analytics/monitoring")
public class AnalyticsMonitoringController {

    private final AnalyticsMonitoringRepository monitoring;
    private final AnalyticsAdminAccessService access;
    private final AnalyticsAdminPaginationValidator pagination;

    public AnalyticsMonitoringController(
            AnalyticsMonitoringRepository monitoring,
            AnalyticsAdminAccessService access,
            AnalyticsAdminPaginationValidator pagination) {

        this.monitoring = monitoring;
        this.access = access;
        this.pagination = pagination;
    }

    @GetMapping("/users")
    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsMonitoringRepository.UserPage users(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        access.requireAccess(
            jwt,
            null,
            AnalyticsAdminAction.SUBJECT_LIST_VIEWED
        );

        pagination.validate(page, size);

        return monitoring.findUsers(page, size);
    }
}