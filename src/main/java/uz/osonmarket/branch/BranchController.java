package uz.osonmarket.branch;

import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;
import uz.osonmarket.catalog.media.RevalidatedImage;

@RestController
@RequestMapping("/api/branches")
public class BranchController {
    private final BranchService branches;

    public BranchController(BranchService branches) {
        this.branches = branches;
    }

    @GetMapping
    public PagedModel<BranchService.CustomerView> list(Pageable pageable, Locale locale) {
        return branches.available(pageable, locale.getLanguage());
    }

    @GetMapping(value = "/{id}/image", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> image(@PathVariable UUID id, WebRequest request) {
        return RevalidatedImage.publicPng(branches.publicImage(id), request);
    }
}
