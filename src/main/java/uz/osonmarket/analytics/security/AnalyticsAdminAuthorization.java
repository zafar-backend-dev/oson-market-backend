package uz.osonmarket.analytics.security;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.auth.persistence.UserRepository;

@Component
public class AnalyticsAdminAuthorization {

    private final UserRepository users;

    public AnalyticsAdminAuthorization(
            UserRepository users) {

        this.users = users;
    }

    public UUID requireAdmin(Jwt jwt) {

        if (jwt == null || jwt.getSubject() == null) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "ANALYTICS_AUTHENTICATION_REQUIRED");
        }

        UUID userId;

        try {

            userId = UUID.fromString(
                jwt.getSubject());

        } catch (IllegalArgumentException ex) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "INVALID_ANALYTICS_IDENTITY");
        }

        var user = users.findById(userId)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "ANALYTICS_USER_NOT_FOUND"));

        if (!"ADMIN".equals(user.getRole())
                || !"ACTIVE".equals(
                    String.valueOf(user.getStatus()))) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "ANALYTICS_ADMIN_REQUIRED");
        }

        return userId;
    }
}