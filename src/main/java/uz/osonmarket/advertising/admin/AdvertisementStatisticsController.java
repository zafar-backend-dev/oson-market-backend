package uz.osonmarket.advertising.admin;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
public class AdvertisementStatisticsController {

    private final AdvertisementStatisticsService service;

    public AdvertisementStatisticsController(
        AdvertisementStatisticsService service
    ) {
        this.service = service;
    }

    @PostMapping(
        "/api/site/advertisements/{id}/events"
    )
    public ResponseEntity<Void> record(
        @PathVariable UUID id,
        @RequestBody AdvertisementStatisticsService.EventInput input,
        @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = jwt == null
            ? null
            : UUID.fromString(jwt.getSubject());

        service.record(id, userId, input);

        return ResponseEntity.noContent()
            .cacheControl(CacheControl.noStore())
            .build();
    }

    @GetMapping(
        "/api/admin/advertisements/{id}/statistics"
    )
    public ResponseEntity<
        AdvertisementStatisticsService.Statistics
    > statistics(
        @PathVariable UUID id,
        @RequestParam(defaultValue = "false") boolean test
    ) {
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.statistics(id, test));
    }

    @GetMapping(
        "/api/admin/advertisements/{id}/statistics/daily"
    )
    public ResponseEntity<List<Map<String, Object>>> daily(
        @PathVariable UUID id,
        @RequestParam(defaultValue = "false") boolean test
    ) {
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.daily(id, test));
    }
}