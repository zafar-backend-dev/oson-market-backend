package uz.osonmarket.analytics.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
public class AnalyticsRateLimitException
        extends RuntimeException {

    public AnalyticsRateLimitException() {
        super("ANALYTICS_RATE_LIMIT_EXCEEDED");
    }
}