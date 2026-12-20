package uz.osonmarket.advertising.admin;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import uz.osonmarket.advertising.admin.AdvertisementModel.Channel;
import uz.osonmarket.advertising.admin.AdvertisementModel.Status;
import uz.osonmarket.advertising.admin.AdvertisementVisibilityPolicy.Placement;
import uz.osonmarket.advertising.admin.AdvertisementStorefrontService.Language;

class AdvertisementPackageDeliveryServiceTest {

    private final UUID id = UUID.randomUUID();
    private final UUID user = UUID.randomUUID();

    private AdvertisementRepository advertisements;
    private AdvertisementDisplaySettingsRepository settings;
    private AdvertisementPackageRepository packages;
    private AdvertisementPackagePreparationService preparation;
    private AdvertisementPackagePreviewGuard guard;

    private AdvertisementPackageDeliveryService service;

    private Advertisement ad;
    private AdvertisementDisplaySettings display;

    @BeforeEach
    void setup() {

        advertisements = mock(AdvertisementRepository.class);
        settings = mock(AdvertisementDisplaySettingsRepository.class);
        packages = mock(AdvertisementPackageRepository.class);
        preparation = mock(AdvertisementPackagePreparationService.class);
        guard = mock(AdvertisementPackagePreviewGuard.class);

        service = new AdvertisementPackageDeliveryService(
            advertisements,
            settings,
            packages,
            preparation,
            guard,
            new AdvertisementVisibilityPolicy()
        );

        ad = new Advertisement();
        ad.id = id;
        ad.status = Status.PUBLISHED;
        ad.webEnabled = true;
        ad.appEnabled = true;

        display = new AdvertisementDisplaySettings();
        display.advertisementId = id;
        display.homeBanner = true;
        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.UNIVERSAL;

        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.TEST_ONLY;

        display.testUserId = user;

        when(advertisements.findById(id))
            .thenReturn(Optional.of(ad));

        when(settings.findById(id))
            .thenReturn(Optional.of(display));
    }

    private void rejected(
            Channel channel,
            Placement placement,
            Language language,
            UUID account) {

        assertNull(service.prepare(
            id, channel, placement, language, account
        ));

        verifyNoInteractions(preparation, guard);
    }

    @Test
    void guestRejected() {
        rejected(Channel.WEB, Placement.HOME_BANNER,
            Language.uz, null);
    }

    @Test
    void differentAccountRejected() {
        rejected(Channel.WEB, Placement.HOME_BANNER,
            Language.uz, UUID.randomUUID());
    }

    @Test
    void publicAudienceRejected() {
        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.ALL_USERS;

        rejected(Channel.WEB, Placement.HOME_BANNER,
            Language.uz, user);
    }

    @Test
    void disabledAudienceRejected() {
        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.DISABLED;

        rejected(Channel.WEB, Placement.HOME_BANNER,
            Language.uz, user);
    }

    @Test
    void draftRejected() {
        ad.status = Status.DRAFT;
        rejected(Channel.WEB, Placement.HOME_BANNER,
            Language.uz, user);
    }

    @Test
    void pausedRejected() {
        ad.status = Status.PAUSED;
        rejected(Channel.WEB, Placement.HOME_BANNER,
            Language.uz, user);
    }

    @Test
    void archivedRejected() {
        ad.status = Status.ARCHIVED;
        rejected(Channel.WEB, Placement.HOME_BANNER,
            Language.uz, user);
    }

    @Test
    void expiredRejected() {
        ad.endsAt = Instant.now().minusSeconds(60);
        rejected(Channel.WEB, Placement.HOME_BANNER,
            Language.uz, user);
    }

    @Test
    void scheduledRejected() {
        ad.startsAt = Instant.now().plusSeconds(3600);
        rejected(Channel.WEB, Placement.HOME_BANNER,
            Language.uz, user);
    }

    @Test
    void disabledWebsiteRejected() {
        ad.webEnabled = false;
        rejected(Channel.WEB, Placement.HOME_BANNER,
            Language.uz, user);
    }

    @Test
    void disabledAndroidRejected() {
        ad.appEnabled = false;
        rejected(Channel.APP, Placement.HOME_BANNER,
            Language.uz, user);
    }

    @Test
    void disabledPlacementRejected() {
        rejected(Channel.WEB, Placement.HOME_POPUP,
            Language.uz, user);
    }

    @Test
    void missingSettingsRejected() {
        when(settings.findById(id))
            .thenReturn(Optional.empty());

        rejected(Channel.WEB, Placement.HOME_BANNER,
            Language.uz, user);
    }

    @Test
    void missingAdvertisementRejected() {
        when(advertisements.findById(id))
            .thenReturn(Optional.empty());

        rejected(Channel.WEB, Placement.HOME_BANNER,
            Language.uz, user);
    }

    @Test
    void missingUniversalPackageRejected() {

        rejected(Channel.WEB, Placement.HOME_BANNER,
            Language.uz, user);

        verify(packages).existsById(
            new AdvertisementPackageId(
                id, AdvertisementPackageId.LocaleSlot.UNIVERSAL
            )
        );
    }

    @Test
    void missingRussianPackageDoesNotFallback() {

        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        rejected(Channel.WEB, Placement.HOME_BANNER,
            Language.ru, user);

        verify(packages).existsById(
            new AdvertisementPackageId(
                id, AdvertisementPackageId.LocaleSlot.RU
            )
        );

        verifyNoMoreInteractions(packages);
    }

    @Test
    void missingUzbekPackageDoesNotFallback() {

        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        rejected(Channel.APP, Placement.HOME_BANNER,
            Language.uz, user);

        verify(packages).existsById(
            new AdvertisementPackageId(
                id, AdvertisementPackageId.LocaleSlot.UZ
            )
        );

        verifyNoMoreInteractions(packages);
    }

    @Test
    void missingLanguageRejected() {
        rejected(Channel.WEB, Placement.HOME_BANNER,
            null, user);
    }

    @Test
    void missingChannelRejected() {
        rejected(null, Placement.HOME_BANNER,
            Language.uz, user);
    }

    @Test
    void missingPlacementRejected() {
        rejected(Channel.WEB, null, Language.uz, user);
    }
}