package uz.osonmarket.analytics.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class AnalyticsValidationException
        extends RuntimeException {

    public AnalyticsValidationException(String message) {
        super(message);
    }
}