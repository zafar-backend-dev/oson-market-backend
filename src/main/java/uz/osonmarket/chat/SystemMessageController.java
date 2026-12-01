package uz.osonmarket.chat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class SystemMessageController {
    private final SystemMessages messages;

    public SystemMessageController(SystemMessages messages) {
        this.messages = messages;
    }

    @GetMapping("/api/profile/system-messages")
    public List<SystemMessages.Message> list(@AuthenticationPrincipal Jwt jwt, java.util.Locale locale,
            @RequestParam(defaultValue="9223372036854775807") @Positive long before) {
        return messages.list(UUID.fromString(jwt.getSubject()), before, "ru".equals(locale.getLanguage()));
    }

    @GetMapping("/api/profile/system-messages/{id}/target")
    public org.springframework.http.ResponseEntity<Map<String,String>> target(@AuthenticationPrincipal Jwt jwt,
                                                                                @PathVariable @Positive long id) {
        String path = messages.target(UUID.fromString(jwt.getSubject()), id);
        return path == null ? org.springframework.http.ResponseEntity.notFound().build()
                : org.springframework.http.ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore())
                        .body(Map.of("path", path));
    }
    @GetMapping("/api/profile/system-messages/unread")
    public Map<String, Long> unread(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("count", messages.unread(UUID.fromString(jwt.getSubject())));
    }

    @PostMapping("/api/profile/system-messages/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(@AuthenticationPrincipal Jwt jwt, @PathVariable @Positive long id) {
        messages.read(UUID.fromString(jwt.getSubject()), id);
    }

    @PostMapping("/api/admin/system-messages")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Integer> send(@Valid @RequestBody Send input) {
        if (input.all() == (input.recipient() != null)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        int count = messages.send(input.recipient(), input.content());
        if (!input.all() && count == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return Map.of("count", count);
    }

    public record Send(boolean all, UUID recipient, @Valid @NotNull SystemMessages.Content content) {}
}
