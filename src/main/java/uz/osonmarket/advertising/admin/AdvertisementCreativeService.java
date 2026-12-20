package uz.osonmarket.advertising.admin;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.auth.persistence.AuthLocks;

@Service
class AdvertisementCreativeService {

    private static final int MAX_HTML_BYTES = 262144;

    private final AdvertisementRepository advertisements;
    private final AdvertisementCreativeRepository creatives;
    private final AdvertisementDisplaySettingsRepository settings;
    private final AdvertisementAssets assets;
    private final AuthLocks locks;

    AdvertisementCreativeService(
        AdvertisementRepository advertisements,
        AdvertisementCreativeRepository creatives,
        AdvertisementDisplaySettingsRepository settings,
        AdvertisementAssets assets,
        AuthLocks locks
    ) {
        this.advertisements = advertisements;
        this.creatives = creatives;
        this.settings = settings;
        this.assets = assets;
        this.locks = locks;
    }

    @Transactional(readOnly = true)
    public List<AdvertisementCreativeDto.View> list(UUID id) {
        requireAdvertisement(id);

        return creatives.findAllByAdvertisementId(id)
            .stream()
            .map(this::view)
            .toList();
    }

    @Transactional
    public AdvertisementCreativeDto.View save(
        UUID id,
        AdvertisementCreativeDto.Input input,
        MultipartFile file
    ) {
        locks.lock("advertisement:" + id);

        var ad = requireAdvertisement(id);

        if (ad.status != AdvertisementModel.Status.DRAFT
            && ad.status != AdvertisementModel.Status.PAUSED) {
            throw new AuthException(
                HttpStatus.CONFLICT,
                "advertisement.invalidStatus"
            );
        }

        var display = settings.findById(id)
            .orElseThrow(() -> new AuthException(
                HttpStatus.CONFLICT,
                "advertisement.displaySettingsRequired"
            ));


        var locale = AdvertisementCreative.LocaleSlot.valueOf(
            input.locale().name()
        );

        var format = AdvertisementCreative.Format.valueOf(
            input.format().name()
        );

        boolean universal = display.contentMode ==
            AdvertisementDisplaySettings.ContentMode.UNIVERSAL;

        if (universal !=
            (locale == AdvertisementCreative.LocaleSlot.UNIVERSAL)) {
            throw invalid();
        }

        var item = creatives
            .findByAdvertisementIdAndLocale(id, locale)
            .orElseGet(AdvertisementCreative::new);

        Instant now = Instant.now();

        item.advertisementId = id;
        item.locale = locale;
        item.format = format;

        if (format == AdvertisementCreative.Format.HTML) {

            String html = input.htmlContent();

            if (file != null
                || html == null
                || html.isBlank()
                || html.indexOf('\0') >= 0
                || html.getBytes(StandardCharsets.UTF_8).length
                    > MAX_HTML_BYTES) {
                throw invalid();
            }

            try {
                item.htmlContent =
                    AdvertisementHtmlPolicy.normalizeHtml(html);
            } catch (IllegalArgumentException ex) {
                throw invalid();
            }
            item.mediaId = null;

        } else {

            if (file == null || file.isEmpty()
                || input.htmlContent() != null) {
                throw invalid();
            }

            UUID mediaId = assets.store(id, file, now);
            var media = assets.metadata(id, mediaId);

            boolean correctFormat =
                format == AdvertisementCreative.Format.IMAGE
                    ? "image/png".equals(media.contentType())
                    : "video/mp4".equals(media.contentType());

            if (!correctFormat) {
                throw invalid();
            }

            item.mediaId = mediaId;
            item.htmlContent = null;
        }

        item.updatedAt = now;

        return view(creatives.save(item));
    }

    private Advertisement requireAdvertisement(UUID id) {
        return advertisements.findById(id)
            .orElseThrow(() -> new AuthException(
                HttpStatus.NOT_FOUND,
                "advertisement.notFound"
            ));
    }

    private AdvertisementCreativeDto.View view(
        AdvertisementCreative item
    ) {
        return new AdvertisementCreativeDto.View(
            item.advertisementId,
            AdvertisementCreativeDto.LocaleSlot.valueOf(
                item.locale.name()
            ),
            AdvertisementCreativeDto.Format.valueOf(
                item.format.name()
            ),
            assets.metadata(
                item.advertisementId,
                item.mediaId
            ),
            item.htmlContent,
            item.createdAt,
            item.updatedAt
        );
    }

    private AuthException invalid() {
        return new AuthException(
            HttpStatus.BAD_REQUEST,
            "advertisement.invalidCreative"
        );
    }
}