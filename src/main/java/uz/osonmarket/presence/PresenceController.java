package uz.osonmarket.presence;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import uz.osonmarket.auth.persistence.UserRepository;

@RestController
@RequestMapping("/api/presence")
public class PresenceController {

    private final PresenceService presence;
    private final UserRepository users;

    public PresenceController(
            PresenceService presence,
            UserRepository users
    ) {
        this.presence = presence;
        this.users = users;
    }

    public record HeartbeatRequest(
            UUID clientId,
            String channel,
            String menu
    ) {}

    public record OfflineRequest(UUID clientId) {}

    private UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    private UUID sessionId(Jwt jwt) {
        return UUID.fromString(jwt.getClaimAsString("sid"));
    }

    @PostMapping("/heartbeat")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void heartbeat(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody HeartbeatRequest request
    ) {
        if (request.clientId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        presence.heartbeat(
            userId(jwt),
            sessionId(jwt),
            request.clientId(),
            request.channel(),
            request.menu()
        );
    }

    @PostMapping("/offline")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void offline(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody OfflineRequest request
    ) {
        if (request.clientId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        presence.offline(
            userId(jwt),
            sessionId(jwt),
            request.clientId()
        );
    }

    @GetMapping("/users/{targetId}")
    public PresenceService.Presence status(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID targetId
    ) {
        var actor = users.findById(userId(jwt))
            .orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        if (!"ADMIN".equals(actor.getRole())
                && !actor.getId().equals(targetId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        if (!users.existsById(targetId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        return presence.status(targetId);
    }
}