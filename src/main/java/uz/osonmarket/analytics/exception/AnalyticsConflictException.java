package uz.osonmarket.analytics.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class AnalyticsConflictException
        extends RuntimeException {

    public AnalyticsConflictException() {
        super("ANALYTICS_EVENT_CONFLICT");
    }
}