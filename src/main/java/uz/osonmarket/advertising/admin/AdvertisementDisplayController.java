package uz.osonmarket.advertising.admin;

import jakarta.validation.Valid;
import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/advertisements/{id}/display")
public class AdvertisementDisplayController {

    private final AdvertisementDisplayService service;

    public AdvertisementDisplayController(
        AdvertisementDisplayService service
    ) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<AdvertisementDisplayDto.View> get(
        @PathVariable UUID id
    ) {
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.get(id));
    }

    @PutMapping
    public ResponseEntity<AdvertisementDisplayDto.View> update(
        @PathVariable UUID id,
        @Valid @RequestBody AdvertisementDisplayDto.Input input
    ) {
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.update(id, input));
    }
}