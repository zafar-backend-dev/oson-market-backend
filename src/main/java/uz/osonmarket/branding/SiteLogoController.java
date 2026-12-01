package uz.osonmarket.branding;

import jakarta.persistence.*;
import java.io.IOException;
import java.time.Instant;
import java.time.Duration;
import org.springframework.web.context.request.WebRequest;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import uz.osonmarket.auth.persistence.AuthLocks;
import uz.osonmarket.catalog.media.CatalogImages;
import uz.osonmarket.catalog.media.ProductImageVariants;
import uz.osonmarket.domain.media.MediaFile;
import uz.osonmarket.profile.AvatarImages;
import uz.osonmarket.profile.AvatarImages.Image;

@RestController
public class SiteLogoController {
    private final SiteLogoService logos;
    private final AvatarImages images;

    public SiteLogoController(SiteLogoService logos, AvatarImages images) {
        this.logos = logos;
        this.images = images;
    }

    public byte[] logoForDocuments() {
        return logos.originalLogo();
    }

    @GetMapping("/api/site/logo")
    public ResponseEntity<byte[]> logo(@RequestParam(required = false) String v,
                                       @RequestParam(defaultValue = "original") String size,
                                       WebRequest request) throws IOException {
        return asset(1, v, "compact".equals(size), request);
    }

    @PutMapping(value = "/api/admin/site/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public LogoView update(@RequestPart("file") MultipartFile file) {
        return logos.replace(images.readAvatar(file));
    }

    @GetMapping("/api/site/branding")
    public ResponseEntity<BrandingView> branding() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(logos.versions());
    }

    @GetMapping(value = "/api/site/brand-banner", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> banner(@RequestParam(defaultValue = "uz") String lang,
                                         @RequestParam(required = false) String v, WebRequest request) throws IOException {
        return asset(bannerId(lang), v, false, request);
    }

    private ResponseEntity<byte[]> asset(int id, String version, boolean compact, WebRequest request) throws IOException {
        var result = logos.read(id, version, compact, request);
        if (result == null) return ResponseEntity.notFound().cacheControl(CacheControl.noStore()).build();
        var response = ResponseEntity.status(result.bytes() == null ? HttpStatus.NOT_MODIFIED : HttpStatus.OK)
                .eTag(result.etag()).cacheControl(result.cache());
        return response.contentType(compact ? MediaType.parseMediaType("image/webp") : MediaType.IMAGE_PNG)
                .body(result.bytes());
    }

    private static int bannerId(String lang) {
        return switch (lang) {
            case "uz" -> 2;
            case "ru" -> 3;
            default -> throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST);
        };
    }

    @PutMapping(value = "/api/admin/site/brand-banner", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public LogoView updateBanner(@RequestParam(defaultValue = "uz") String lang, @RequestPart("file") MultipartFile file) {
        return logos.replaceBanner(bannerId(lang), images.read(file));
    }

    @DeleteMapping("/api/admin/site/brand-banner")
    public ResponseEntity<Void> removeBanner(@RequestParam(defaultValue = "uz") String lang) {
        logos.removeBanner(bannerId(lang));
        return ResponseEntity.noContent().build();
    }

    public record BrandingView(Instant logoVersion, Instant bannerVersion, Instant bannerRuVersion) {}

    @Bean
    ApplicationRunner seedSiteLogo() {
        return args -> logos.seed();
    }

    public record LogoView(String url, Instant updatedAt) {}
}

@Service
class SiteLogoService {
    private static final String NAMESPACE = "site-logo";
    private final EntityManager em;
    private final CatalogImages images;
    private final AuthLocks locks;
    private final ProductImageVariants variants;

    SiteLogoService(EntityManager em, CatalogImages images, AuthLocks locks, ProductImageVariants variants) {
        this.em = em;
        this.images = images;
        this.locks = locks;
        this.variants = variants;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Asset read(int id, String version, boolean compact, WebRequest request) throws IOException {
        var logo = em.find(SiteLogo.class, id);
        if (logo == null) return null;
        var mediaId = logo.media.getId();
        String etag = "\"" + mediaId + (compact ? "-webp-384-v1" : "") + "\"";
        boolean versionMatches = logo.updatedAt.toString().equals(version);
        var cache = versionMatches ? CacheControl.maxAge(Duration.ofDays(30)).cachePublic().immutable()
                : CacheControl.noCache().cachePublic();
        if (request.checkNotModified(etag)) return new Asset(etag, cache, null);
        return new Asset(etag, cache, compact
                ? variants.webp(mediaId, 384, () -> images.readMedia(logo.media)) : images.readMedia(logo.media));
    }

    @Transactional(readOnly = true)
    public byte[] originalLogo() {
        var logo = em.find(SiteLogo.class, 1);
        return logo == null ? null : images.readMedia(logo.media);
    }

    record Asset(String etag, CacheControl cache, byte[] bytes) {}

    @Transactional
    public void seed() throws IOException {
        locks.lock(NAMESPACE);
        var current = em.find(SiteLogo.class, 1);
        if (current != null) {
            warmCompactLogo(current.media);
            return;
        }
        try (var input = new ClassPathResource("branding/llogo.png").getInputStream()) {
            byte[] bytes = input.readAllBytes();
            try (var metadata = new java.io.ByteArrayInputStream(bytes)) {
                var image = javax.imageio.ImageIO.read(metadata);
                if (image == null) throw new IOException("Invalid bundled site logo");
                store(null, new Image(bytes, image.getWidth(), image.getHeight()), 1, NAMESPACE, "/api/site/logo");
            }
        }
    }

    @Transactional
    public SiteLogoController.LogoView replace(Image image) {
        locks.lock(NAMESPACE);
        return store(em.find(SiteLogo.class, 1), image, 1, NAMESPACE, "/api/site/logo");
    }

    @Transactional(readOnly = true)
    public SiteLogoController.BrandingView versions() {
        var logo = em.find(SiteLogo.class, 1);
        var banner = em.find(SiteLogo.class, 2);
        var russian = em.find(SiteLogo.class, 3);
        return new SiteLogoController.BrandingView(logo == null ? null : logo.updatedAt,
                banner == null ? null : banner.updatedAt, russian == null ? null : russian.updatedAt);
    }

    @Transactional
    public SiteLogoController.LogoView replaceBanner(int id, Image image) {
        String namespace = id == 2 ? "site-banner" : "site-banner-ru";
        locks.lock(namespace);
        return store(em.find(SiteLogo.class, id), image, id, namespace,
                "/api/site/brand-banner?lang=" + (id == 2 ? "uz" : "ru"));
    }

    @Transactional
    public void removeBanner(int id) {
        String namespace = id == 2 ? "site-banner" : "site-banner-ru";
        locks.lock(namespace);
        var banner = em.find(SiteLogo.class, id);
        if (banner == null) return;
        em.remove(banner);
        em.flush();
        images.deleteOwned(banner.media, namespace);
    }

    private SiteLogoController.LogoView store(SiteLogo current, Image image, int id, String namespace, String url) {
        var logo = current == null ? new SiteLogo() : current;
        logo.id = id;
        var previous = logo.media;
        logo.media = images.store(image, namespace);
        logo.updatedAt = Instant.now();
        if (current == null) em.persist(logo);
        em.flush();
        if (id == 1) warmCompactLogo(logo.media);
        images.deleteOwned(previous, namespace);
        return new SiteLogoController.LogoView(url, logo.updatedAt);
    }

    private void warmCompactLogo(MediaFile media) {
        try {
            variants.webp(media.getId(), 384, () -> images.readMedia(media));
        } catch (IOException e) {
            org.slf4j.LoggerFactory.getLogger(SiteLogoService.class)
                    .warn("Compact site logo could not be prepared", e);
        }
    }
}

@Entity
@Table(name = "site_logo")
class SiteLogo {
    @Id
    Integer id = 1;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    MediaFile media;

    @Column(nullable = false)
    Instant updatedAt;
}
