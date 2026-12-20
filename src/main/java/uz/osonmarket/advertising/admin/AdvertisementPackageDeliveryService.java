package uz.osonmarket.advertising.admin;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;

import uz.osonmarket.advertising.admin.AdvertisementModel.Channel;
import uz.osonmarket.advertising.admin.AdvertisementVisibilityPolicy.Placement;
import uz.osonmarket.advertising.admin.AdvertisementStorefrontService.Language;

@Service
final class AdvertisementPackageDeliveryService {

    private final AdvertisementRepository advertisements;
    private final AdvertisementDisplaySettingsRepository settings;
    private final AdvertisementPackageRepository packages;
    private final AdvertisementPackagePreparationService preparation;
    private final AdvertisementPackagePreviewGuard guard;
    private final AdvertisementVisibilityPolicy policy;

    AdvertisementPackageDeliveryService(
            AdvertisementRepository advertisements,
            AdvertisementDisplaySettingsRepository settings,
            AdvertisementPackageRepository packages,
            AdvertisementPackagePreparationService preparation,
            AdvertisementPackagePreviewGuard guard,
            AdvertisementVisibilityPolicy policy) {

        this.advertisements = advertisements;
        this.settings = settings;
        this.packages = packages;
        this.preparation = preparation;
        this.guard = guard;
        this.policy = policy;
    }

    record Content(
        UUID advertisementId,
        AdvertisementPackageId.LocaleSlot locale,
        String sha256,
        String html,
        boolean javaScriptEnabled
    ) {}

    Content prepare(
            UUID id,
            Channel channel,
            Placement placement,
            Language language,
            UUID userId) {

        if (id == null
                || channel == null
                || placement == null
                || language == null) {
            return null;
        }

        var locale = allowedLocale(
            id, channel, placement, language, userId
        );

        if (locale == null) {
            return null;
        }

        try {

            return guard.execute(() -> {

                var current = allowedLocale(
                    id, channel, placement,
                    language, userId
                );

                if (current != locale) {
                    return null;
                }

                var prepared =
                    preparation.preparePreview(
                        id, locale
                    );

                String html =
                    AdvertisementPackagePreviewDocument
                        .build(prepared);

                var latest = allowedLocale(
                    id, channel, placement,
                    language, userId
                );

                if (latest != locale) {
                    return null;
                }

                return new Content(
                    id,
                    locale,
                    prepared.metadata().sha256(),
                    html,
                    false
                );
            });
        }
        catch (IllegalArgumentException error) {
            return null;
        }
        catch (
            AdvertisementPackagePreviewGuard
                .PreviewBusyException error
        ) {
            return null;
        }
    }

    @FunctionalInterface
    interface ContentWriter {

        void write(Content content)
            throws java.io.IOException;
    }

    boolean deliverProtected(
            UUID id,
            Channel channel,
            Placement placement,
            Language language,
            UUID userId,
            ContentWriter writer)
            throws java.io.IOException {

        java.util.Objects.requireNonNull(writer);

        if (id == null
                || channel == null
                || placement == null
                || language == null) {
            return false;
        }

        var locale = allowedLocale(
            id, channel, placement, language, userId
        );

        if (locale == null) {
            return false;
        }

        return guard.executeChecked(() -> {

            Content content;

            try {
                var current = allowedLocale(
                    id, channel, placement,
                    language, userId
                );

                if (current != locale) {
                    return false;
                }

                var prepared =
                    preparation.preparePreview(id, locale);

                String html =
                    AdvertisementPackagePreviewDocument
                        .build(prepared);

                var latest = allowedLocale(
                    id, channel, placement,
                    language, userId
                );

                if (latest != locale) {
                    return false;
                }

                content = new Content(
                    id,
                    locale,
                    prepared.metadata().sha256(),
                    html,
                    false
                );
            }
            catch (IllegalArgumentException error) {
                return false;
            }

            writer.write(content);

            return true;
        });
    }

    private AdvertisementPackageId.LocaleSlot allowedLocale(
            UUID id,
            Channel channel,
            Placement placement,
            Language language,
            UUID userId) {

        var ad = advertisements.findById(id)
            .orElse(null);

        var display = settings.findById(id)
            .orElse(null);

        if (!policy.allows(
                ad, display, channel, placement,
                userId, Instant.now())) {
            return null;
        }

        if (display == null
                || display.contentMode == null) {
            return null;
        }

        var locale = display.contentMode
                == AdvertisementDisplaySettings
                    .ContentMode.UNIVERSAL
            ? AdvertisementPackageId.LocaleSlot.UNIVERSAL
            : language == Language.ru
                ? AdvertisementPackageId.LocaleSlot.RU
                : AdvertisementPackageId.LocaleSlot.UZ;

        if (!packages.existsById(
                new AdvertisementPackageId(id, locale))) {
            return null;
        }

        return locale;
    }
}