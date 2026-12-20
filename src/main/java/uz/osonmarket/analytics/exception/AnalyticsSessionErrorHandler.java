package uz.osonmarket.analytics.exception;

import java.util.Map;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(
    basePackages = "uz.osonmarket.analytics"
)
public class AnalyticsSessionErrorHandler {

    @ExceptionHandler(
        AnalyticsSessionExpiredException.class
    )
    public ResponseEntity<Map<String, String>> expired(
            AnalyticsSessionExpiredException exception) {

        return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .cacheControl(CacheControl.noStore())
            .body(Map.of(
                "code", "ANALYTICS_SESSION_EXPIRED",
                "message", "ANALYTICS_SESSION_EXPIRED"
            ));
    }
}