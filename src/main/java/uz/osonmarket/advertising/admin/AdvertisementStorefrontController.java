package uz.osonmarket.advertising.admin;

import java.util.List;
import java.util.UUID;

import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import uz.osonmarket.advertising.admin.AdvertisementModel.Channel;
import uz.osonmarket.advertising.admin.AdvertisementVisibilityPolicy.Placement;
import uz.osonmarket.advertising.admin.AdvertisementStorefrontService.Language;

@RestController
@RequestMapping("/api/site/advertisements")
public class AdvertisementStorefrontController {

    private final AdvertisementStorefrontService service;

    public AdvertisementStorefrontController(
            AdvertisementStorefrontService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<AdvertisementStorefrontService.Delivery>>
            list(
                @RequestParam Channel channel,
                @RequestParam Placement placement,
                @RequestParam(defaultValue = "uz") Language language,
                @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .header("Vary", "Authorization")
            .body(service.list(
                channel, placement, language, userId(jwt)
            ));
    }

    @GetMapping("/{id}/media")
    public ResponseEntity<? extends Resource> media(
            @PathVariable UUID id,
            @RequestParam Channel channel,
            @RequestParam Placement placement,
            @RequestParam(defaultValue = "uz") Language language,
            @AuthenticationPrincipal Jwt jwt) {

        return service.media(
            id, channel, placement, language, userId(jwt)
        );
    }

    private UUID userId(Jwt jwt) {
        return jwt == null
            ? null
            : UUID.fromString(jwt.getSubject());
    }
}