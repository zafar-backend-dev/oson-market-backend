package uz.osonmarket.catalog.favorite;

import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

    private final FavoriteService service;

    public FavoriteController(FavoriteService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<UUID>> list(
            @AuthenticationPrincipal Jwt jwt) {
        return response(service.list(viewer(jwt)));
    }

    @GetMapping("/{productId}")
    public ResponseEntity<FavoriteService.FavoriteState> status(
            @PathVariable UUID productId,
            @AuthenticationPrincipal Jwt jwt) {
        return response(service.status(viewer(jwt), productId));
    }

    @PutMapping("/{productId}")
    public ResponseEntity<FavoriteService.FavoriteState> add(
            @PathVariable UUID productId,
            @AuthenticationPrincipal Jwt jwt) {
        return response(service.add(viewer(jwt), productId));
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<FavoriteService.FavoriteState> remove(
            @PathVariable UUID productId,
            @AuthenticationPrincipal Jwt jwt) {
        return response(service.remove(viewer(jwt), productId));
    }

    private static UUID viewer(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        try {
            return UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
    }

    private static <T> ResponseEntity<T> response(T body) {
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(body);
    }
}
