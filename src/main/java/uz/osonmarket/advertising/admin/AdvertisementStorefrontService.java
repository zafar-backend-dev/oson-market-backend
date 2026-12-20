package uz.osonmarket.advertising.admin;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.advertising.admin.AdvertisementModel.Channel;
import uz.osonmarket.advertising.admin.AdvertisementVisibilityPolicy.Placement;

@Service
class AdvertisementStorefrontService {

    private final AdvertisementRepository advertisements;
    private final AdvertisementDisplaySettingsRepository settings;
    private final AdvertisementCreativeRepository creatives;
    private final AdvertisementVisibilityPolicy policy;
    private final AdvertisementAssets assets;
    private final AdvertisementPackageRepository packages;

    AdvertisementStorefrontService(
            AdvertisementRepository advertisements,
            AdvertisementDisplaySettingsRepository settings,
            AdvertisementCreativeRepository creatives,
            AdvertisementVisibilityPolicy policy,
            AdvertisementAssets assets,
            AdvertisementPackageRepository packages) {

        this.advertisements = advertisements;
        this.settings = settings;
        this.creatives = creatives;
        this.policy = policy;
        this.assets = assets;
        this.packages = packages;
    }

    enum Language {
        uz, ru
    }

    record Delivery(
        UUID id,
        String title,
        String description,
        String format,
        String mediaUrl,
        String htmlContent,
        String targetUrl,
        int closeDelaySeconds,
        String popupFrequency,
        Integer popupIntervalMinutes,
        Instant endsAt,
        String packageUrl,
        String packageSha256
    ) {}

    @Transactional(readOnly = true)
    public List<Delivery> list(
            Channel channel,
            Placement placement,
            Language language,
            UUID userId) {

        Instant now = Instant.now();

        return settings.findAll().stream()
            .map(display -> advertisements
                .findById(display.advertisementId)
                .filter(ad -> policy.allows(
                    ad, display, channel, placement,
                    userId, now
                ))
                .orElse(null))
            .filter(Objects::nonNull)
            .sorted(Comparator
                .comparingInt((Advertisement ad) -> ad.sortOrder)
                .thenComparing(ad -> ad.id))
            .map(ad -> delivery(
                ad, channel, placement, language, userId, now
            ))
            .filter(Objects::nonNull)
            .limit(20)
            .toList();
    }

    private Delivery delivery(
            Advertisement ad,
            Channel channel,
            Placement placement,
            Language language,
            UUID userId,
            Instant now) {

        var display = settings.findById(ad.id).orElse(null);

        if (!policy.allows(
                ad, display, channel, placement, userId, now)) {
            return null;
        }

        if (packages.existsById_AdvertisementId(ad.id)) {
            return packageDelivery(
                ad, display, channel,
                placement, language, userId
            );
        }

        var creative = creative(ad.id, display, language);

        if (creative == null || creative.format == null) {
            return null;
        }

        boolean html =
            creative.format == AdvertisementCreative.Format.HTML;

        String validatedHtml = null;

        if (html) {
            // Audience authorization is enforced by visibility policy.
            if (!policy.allows(
                    ad, display, channel, placement, userId, now)) {
                return null;
            }

            validatedHtml =
                AdvertisementHtmlPublicationPolicy
                    .validatedContent(creative);

            if (validatedHtml == null) {
                return null;
            }
        }

        if (!html && creative.mediaId == null) {
            return null;
        }

        String mediaUrl = html ? null :
            "/api/site/advertisements/" + ad.id
            + "/media?channel=" + channel.name()
            + "&placement=" + placement.name()
            + "&language=" + language.name();

        return new Delivery(
            ad.id,
            language == Language.ru ? ad.titleRu : ad.titleUz,
            language == Language.ru
                ? ad.descriptionRu : ad.descriptionUz,
            creative.format.name(),
            mediaUrl,
            validatedHtml,
            ad.targetUrl,
            placement == Placement.HOME_POPUP
                ? display.closeDelaySeconds : 0,
            placement == Placement.HOME_POPUP
                ? display.popupFrequency.name() : null,
            placement == Placement.HOME_POPUP
                ? display.popupIntervalMinutes : null,
            ad.endsAt,
            null,
            null
        );
    }

    private Delivery packageDelivery(
            Advertisement ad,
            AdvertisementDisplaySettings display,
            Channel channel,
            Placement placement,
            Language language,
            UUID userId) {

        if (language == null
                || display.contentMode == null
                || !policy.allows(
                    ad, display, channel, placement,
                    userId, Instant.now())) {
            return null;
        }

        var locale = display.contentMode
                == AdvertisementDisplaySettings
                    .ContentMode.UNIVERSAL
            ? AdvertisementPackageId.LocaleSlot.UNIVERSAL
            : language == Language.ru
                ? AdvertisementPackageId.LocaleSlot.RU
                : AdvertisementPackageId.LocaleSlot.UZ;

        var expectedId =
            new AdvertisementPackageId(ad.id, locale);

        var metadata = packages
            .findMetadataByAdvertisementId(ad.id)
            .stream()
            .filter(item -> item != null
                && expectedId.equals(item.getId()))
            .findFirst()
            .orElse(null);

        if (metadata == null
                || metadata.getSha256() == null
                || !metadata.getSha256()
                    .matches("[a-f0-9]{64}")) {
            return null;
        }

        String packageUrl =
            "/api/site/advertisements/" + ad.id
            + "/package?channel=" + channel.name()
            + "&placement=" + placement.name()
            + "&language=" + language.name();

        return new Delivery(
            ad.id,
            language == Language.ru
                ? ad.titleRu : ad.titleUz,
            language == Language.ru
                ? ad.descriptionRu : ad.descriptionUz,
            "PACKAGE",
            null,
            null,
            ad.targetUrl,
            placement == Placement.HOME_POPUP
                ? display.closeDelaySeconds : 0,
            placement == Placement.HOME_POPUP
                ? display.popupFrequency.name() : null,
            placement == Placement.HOME_POPUP
                ? display.popupIntervalMinutes : null,
            ad.endsAt,
            packageUrl,
            metadata.getSha256()
        );
    }

    private AdvertisementCreative creative(
            UUID id,
            AdvertisementDisplaySettings display,
            Language language) {

        if (display.contentMode == null) {
            return null;
        }

        var locale = display.contentMode ==
                AdvertisementDisplaySettings.ContentMode.UNIVERSAL
            ? AdvertisementCreative.LocaleSlot.UNIVERSAL
            : language == Language.ru
                ? AdvertisementCreative.LocaleSlot.RU
                : AdvertisementCreative.LocaleSlot.UZ;

        return creatives
            .findByAdvertisementIdAndLocale(id, locale)
            .orElse(null);
    }

    @Transactional(readOnly = true)
    public ResponseEntity<? extends Resource> media(
            UUID id,
            Channel channel,
            Placement placement,
            Language language,
            UUID userId) {

        var ad = advertisements.findById(id).orElse(null);
        var display = settings.findById(id).orElse(null);

        if (!policy.allows(
                ad, display, channel, placement,
                userId, Instant.now())) {
            throw notFound();
        }

        if (packages.existsById_AdvertisementId(id)) {
            throw notFound();
        }

        var creative = creative(id, display, language);

        if (creative == null
                || creative.mediaId == null
                || creative.format == null
                || creative.format == AdvertisementCreative.Format.HTML) {
            throw notFound();
        }

        var metadata = assets.metadata(id, creative.mediaId);

        String expected =
            creative.format == AdvertisementCreative.Format.IMAGE
                ? "image/png" : "video/mp4";

        if (metadata == null
                || !expected.equals(metadata.contentType())) {
            throw notFound();
        }

        var response = assets.read(id, creative.mediaId);

        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(expected))
            .cacheControl(CacheControl.noStore())
            .header("X-Content-Type-Options", "nosniff")
            .header("Vary", "Authorization")
            .body(response.getBody());
    }

    private AuthException notFound() {
        return new AuthException(
            HttpStatus.NOT_FOUND,
            "advertisement.notFound"
        );
    }
}