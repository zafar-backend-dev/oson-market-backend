package uz.osonmarket.analytics.maintenance;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@ConditionalOnProperty(
        prefix = "app.analytics.reconciliation",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = false
)
public class AnalyticsMaintenanceConfiguration {
}