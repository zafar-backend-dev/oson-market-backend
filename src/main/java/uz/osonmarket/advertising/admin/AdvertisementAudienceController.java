package uz.osonmarket.advertising.admin;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/advertisements")
public class AdvertisementAudienceController {

    private final AdvertisementAudienceService service;

    public AdvertisementAudienceController(
        AdvertisementAudienceService service
    ) {
        this.service = service;
    }

    @GetMapping("/{id}/audience")
    public ResponseEntity<AdvertisementAudienceDto.View> get(
        @PathVariable UUID id
    ) {
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.get(id));
    }

    @PutMapping("/{id}/audience")
    public ResponseEntity<AdvertisementAudienceDto.View> update(
        @PathVariable UUID id,
        @Valid @RequestBody AdvertisementAudienceDto.Input input,
        @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.update(
                id, input, UUID.fromString(jwt.getSubject())
            ));
    }

    public record AccountInput(
        @NotBlank @Email @Size(max = 254) String email
    ) {}

    @PostMapping("/audience/resolve-account")
    public ResponseEntity<AdvertisementAudienceService.AccountView>
        resolveAccount(@Valid @RequestBody AccountInput input) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.resolveAccount(input.email()));
    }
}