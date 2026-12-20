package uz.osonmarket.analytics.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class AnalyticsSessionExpiredException
        extends RuntimeException {

    public AnalyticsSessionExpiredException() {
        super("ANALYTICS_SESSION_EXPIRED");
    }
}