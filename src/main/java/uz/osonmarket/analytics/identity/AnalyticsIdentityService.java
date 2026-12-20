package uz.osonmarket.analytics.identity;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.auth.persistence.UserRepository;
import uz.osonmarket.analytics.repository.AnalyticsSubjectRepository;

@Service
public class AnalyticsIdentityService {

    private final AnalyticsSubjectRepository subjects;
    private final UserRepository users;

    public AnalyticsIdentityService(
            AnalyticsSubjectRepository subjects,
            UserRepository users) {

        this.subjects = subjects;
        this.users = users;
    }

    public UUID requireUserId(Jwt jwt) {

        if (jwt == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED);
        }

        UUID userId;

        try {
            userId = UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED);
        }

        var user = users.findById(userId)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED));

        if (!"ACTIVE".equals(user.getStatus())
                || user.getEmailVerifiedAt() == null) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN);
        }

        if ("ADMIN".equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN);
        }

        return userId;
    }

    @Transactional
    public AnalyticsSubject resolve(Jwt jwt) {

        UUID userId = requireUserId(jwt);

        return subjects.findByUserId(userId)
                .orElseGet(() ->
                    subjects.createForUser(userId));
    }
}