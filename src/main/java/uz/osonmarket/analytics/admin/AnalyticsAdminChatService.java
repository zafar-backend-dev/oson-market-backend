package uz.osonmarket.analytics.admin;

import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.dto.request.AnalyticsChatReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsChatReportPage;
import uz.osonmarket.analytics.enums.AnalyticsAdminAction;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;
import uz.osonmarket.analytics.repository.AnalyticsAdminChatRepository;
import uz.osonmarket.analytics.security.AnalyticsAdminAccessService;
import uz.osonmarket.analytics.security.AnalyticsAdminSubjectAccess;
import uz.osonmarket.analytics.validation.AnalyticsAdminPeriodValidator;
import uz.osonmarket.analytics.validation.AnalyticsAdminPaginationValidator;

@Service
public class AnalyticsAdminChatService {

    private final AnalyticsAdminChatRepository chats;
    private final AnalyticsAdminAccessService access;
    private final AnalyticsAdminSubjectAccess subjectAccess;
    private final AnalyticsAdminPeriodValidator periods;
    private final AnalyticsAdminPaginationValidator pagination;

    public AnalyticsAdminChatService(
            AnalyticsAdminChatRepository chats,
            AnalyticsAdminAccessService access,
            AnalyticsAdminSubjectAccess subjectAccess,
            AnalyticsAdminPeriodValidator periods,
            AnalyticsAdminPaginationValidator pagination) {

        this.chats = chats;
        this.access = access;
        this.subjectAccess = subjectAccess;
        this.periods = periods;
        this.pagination = pagination;
    }

    @Transactional(readOnly = true, timeout = 15)
    public AnalyticsChatReportPage report(
            Jwt jwt,
            AnalyticsChatReportRequest request) {

        if (request != null && request.subjectId() != null) {

            subjectAccess.requireAccess(
                jwt,
                request.subjectId(),
                AnalyticsAdminAction.SUBJECT_CHAT_STATISTICS_VIEWED
            );

        } else {

            access.requireAccess(
                jwt,
                null,
                AnalyticsAdminAction.CHAT_STATISTICS_VIEWED
            );
        }

        if (request == null) {
            throw new AnalyticsValidationException(
                "CHAT_REPORT_REQUIRED");
        }

        periods.validate(request.from(), request.to());
        pagination.validate(request.page(), request.size());

        if (request.channel() != null
                && !Set.of("WEB", "APP", "IOS")
                    .contains(request.channel())) {

            throw new AnalyticsValidationException(
                "INVALID_ANALYTICS_CHANNEL");
        }

        var summary = chats.summary(request);
        var products = chats.products(request);

        return new AnalyticsChatReportPage(
            summary,
            List.copyOf(products.subList(
                0,
                Math.min(products.size(), request.size())
            )),
            request.page(),
            request.size(),
            products.size() > request.size(),
            request.channel() == null
                && chats.serverEventsAvailable(),
            chats.serverProductAttributionAvailable()
        );
    }
}