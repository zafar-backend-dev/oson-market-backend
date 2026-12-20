package uz.osonmarket.advertising.admin;

import java.util.List;
import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/advertisements/{id}/packages")
public class AdvertisementPackageController {

    private final AdvertisementPackageService service;

    public AdvertisementPackageController(
            AdvertisementPackageService service) {

        this.service = service;
    }

    @GetMapping(
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<List<AdvertisementPackageService.View>>
            list(@PathVariable("id") UUID id) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.list(id));
    }

    @PutMapping(
        path = "/{locale}",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<AdvertisementPackageService.View>
            upload(
                @PathVariable("id") UUID id,
                @PathVariable("locale")
                AdvertisementPackageId.LocaleSlot locale,
                @RequestPart("file") MultipartFile file) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.save(id, locale, file));
    }
}