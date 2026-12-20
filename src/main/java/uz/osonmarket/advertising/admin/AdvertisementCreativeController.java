package uz.osonmarket.advertising.admin;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/advertisements/{id}/creatives")
public class AdvertisementCreativeController {

    private final AdvertisementCreativeService service;

    public AdvertisementCreativeController(
        AdvertisementCreativeService service
    ) {
        this.service = service;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<AdvertisementCreativeDto.View>> list(
        @PathVariable UUID id
    ) {
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.list(id));
    }

    @PutMapping(
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<AdvertisementCreativeDto.View> upload(
        @PathVariable UUID id,
        @Valid @RequestPart("creative")
        AdvertisementCreativeDto.Input input,
        @RequestPart(value = "file", required = false)
        MultipartFile file
    ) {
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.save(id, input, file));
    }

    @PutMapping(
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<AdvertisementCreativeDto.View> saveHtml(
        @PathVariable UUID id,
        @Valid @RequestBody
        AdvertisementCreativeDto.Input input
    ) {
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.save(id, input, null));
    }
}