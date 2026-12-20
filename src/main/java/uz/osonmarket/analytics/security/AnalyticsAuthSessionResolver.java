package uz.osonmarket.analytics.security;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

public final class AnalyticsAuthSessionResolver {

    private AnalyticsAuthSessionResolver() {
    }

    public static UUID requireCurrent() {

        var authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken token)
                || !token.isAuthenticated()) {
            throw unauthorized();
        }

        Object claim = token.getToken()
                .getClaims().get("sid");

        if (!(claim instanceof String value)
                || value.length() != 36) {
            throw unauthorized();
        }

        try {
            UUID id = UUID.fromString(value);

            if (!id.toString().equalsIgnoreCase(value)) {
                throw unauthorized();
            }

            return id;

        } catch (IllegalArgumentException exception) {
            throw unauthorized();
        }
    }

    private static ResponseStatusException unauthorized() {

        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "ANALYTICS_AUTH_SESSION_REQUIRED");
    }
}