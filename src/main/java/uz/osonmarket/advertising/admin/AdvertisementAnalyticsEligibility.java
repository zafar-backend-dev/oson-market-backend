package uz.osonmarket.advertising.admin;

import java.time.Instant;
import java.util.UUID;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.auth.persistence.UserRepository;

@Service
public class AdvertisementAnalyticsEligibility {

    private static final Set<String> EVENTS = Set.of(
        "ADVERTISEMENT_VIEWED",
        "ADVERTISEMENT_CLICKED",
        "ADVERTISEMENT_CLOSED",
        "ADVERTISEMENT_VIEW_DURATION",
        "ADVERTISEMENT_VIDEO_STARTED",
        "ADVERTISEMENT_VIDEO_COMPLETED"
    );

    private final AdvertisementRepository advertisements;
    private final AdvertisementDisplaySettingsRepository settings;
    private final AdvertisementCreativeRepository creatives;
    private final AdvertisementPackageRepository packages;
    private final AdvertisementVisibilityPolicy visibility;
    private final UserRepository users;

    public AdvertisementAnalyticsEligibility(
            AdvertisementRepository advertisements,
            AdvertisementDisplaySettingsRepository settings,
            AdvertisementCreativeRepository creatives,
            AdvertisementPackageRepository packages,
            AdvertisementVisibilityPolicy visibility,
            UserRepository users) {

        this.advertisements = advertisements;
        this.settings = settings;
        this.creatives = creatives;
        this.packages = packages;
        this.visibility = visibility;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public boolean allows(
            UUID userId,
            UUID advertisementId,
            String channelCode,
            String languageCode,
            String placementCode,
            String eventType,
            Instant occurredAt) {

        if (userId == null
                || advertisementId == null
                || channelCode == null
                || languageCode == null
                || placementCode == null
                || eventType == null
                || occurredAt == null
                || !EVENTS.contains(eventType)) {
            return false;
        }

        var user = users.findById(userId).orElse(null);

        if (user == null
                || !"USER".equals(String.valueOf(user.getRole()))
                || !"ACTIVE".equals(String.valueOf(user.getStatus()))
                || user.isReviewerTestAccount()) {
            return false;
        }

        AdvertisementModel.Channel channel;
        AdvertisementVisibilityPolicy.Placement placement;

        try {
            channel = AdvertisementModel.Channel.valueOf(
                channelCode
            );

            placement =
                AdvertisementVisibilityPolicy.Placement.valueOf(
                    placementCode
                );

        } catch (IllegalArgumentException ex) {
            return false;
        }

        if (!"uz".equals(languageCode)
                && !"ru".equals(languageCode)) {
            return false;
        }

        var ad = advertisements.findById(
            advertisementId
        ).orElse(null);

        var display = settings.findById(
            advertisementId
        ).orElse(null);

        if (ad == null || display == null) {
            return false;
        }

        if (display.audienceMode !=
                AdvertisementDisplaySettings
                    .AudienceMode.ALL_USERS) {
            return false;
        }

        if (display.audienceUpdatedAt == null
                || display.audienceUpdatedAt.isAfter(
                    occurredAt
                )) {
            return false;
        }

        Instant now = Instant.now();

        if (occurredAt.isAfter(now)) {
            return false;
        }

        if (ad.updatedAt == null
                || ad.updatedAt.isAfter(occurredAt)
                || display.updatedAt == null
                || display.updatedAt.isAfter(occurredAt)) {
            return false;
        }

        if (!visibility.allows(
                ad,
                display,
                channel,
                placement,
                userId,
                occurredAt)) {
            return false;
        }

        if (!visibility.allows(
                ad,
                display,
                channel,
                placement,
                userId,
                now)) {
            return false;
        }

        if ("ADVERTISEMENT_CLOSED".equals(eventType)
                && placement !=
                    AdvertisementVisibilityPolicy
                        .Placement.HOME_POPUP) {
            return false;
        }

        boolean videoEvent =
            "ADVERTISEMENT_VIDEO_STARTED".equals(eventType)
            || "ADVERTISEMENT_VIDEO_COMPLETED".equals(
                eventType
            );

        if (display.contentMode == null) {
            return false;
        }

        boolean universal = display.contentMode ==
            AdvertisementDisplaySettings.ContentMode.UNIVERSAL;

        if (packages.existsById_AdvertisementId(
                advertisementId)) {

            if (videoEvent) {
                return false;
            }

            var locale = universal
                ? AdvertisementPackageId.LocaleSlot.UNIVERSAL
                : "ru".equals(languageCode)
                    ? AdvertisementPackageId.LocaleSlot.RU
                    : AdvertisementPackageId.LocaleSlot.UZ;

            var expectedId = new AdvertisementPackageId(
                advertisementId,
                locale
            );

            return packages
                .findMetadataByAdvertisementId(advertisementId)
                .stream()
                .anyMatch(item ->
                    item != null
                    && expectedId.equals(item.getId())
                    && item.getSha256() != null
                    && item.getSha256().matches("[a-f0-9]{64}")
                );
        }

        var locale = universal
            ? AdvertisementCreative.LocaleSlot.UNIVERSAL
            : "ru".equals(languageCode)
                ? AdvertisementCreative.LocaleSlot.RU
                : AdvertisementCreative.LocaleSlot.UZ;

        var creative = creatives
            .findByAdvertisementIdAndLocale(
                advertisementId,
                locale
            )
            .orElse(null);

        if (creative == null
                || creative.format == null
                || creative.updatedAt == null
                || creative.updatedAt.isAfter(occurredAt)) {
            return false;
        }

        if (videoEvent
                && creative.format !=
                    AdvertisementCreative.Format.VIDEO) {
            return false;
        }

        if (creative.format ==
                AdvertisementCreative.Format.HTML) {

            return AdvertisementHtmlPublicationPolicy
                .validatedContent(creative) != null;
        }

        return creative.mediaId != null;
    }
}