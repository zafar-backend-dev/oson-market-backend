package uz.osonmarket.advertising.admin;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import uz.osonmarket.auth.api.AuthException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import static uz.osonmarket.advertising.admin.AdvertisementModel.Channel.*;
import static uz.osonmarket.advertising.admin.AdvertisementVisibilityPolicy.Placement.*;
import static uz.osonmarket.advertising.admin.AdvertisementStorefrontService.Language.*;
import static uz.osonmarket.advertising.admin.AdvertisementPackageId.LocaleSlot.*;

class AdvertisementPackageStorefrontTest {

    private final UUID id = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();

    private final String hash = "a".repeat(64);

    private AdvertisementRepository advertisements;
    private AdvertisementDisplaySettingsRepository settings;
    private AdvertisementCreativeRepository creatives;
    private AdvertisementPackageRepository packages;
    private AdvertisementAssets assets;

    private Advertisement ad;
    private AdvertisementDisplaySettings display;
    private AdvertisementStorefrontService service;

    @BeforeEach
    void setup() {

        advertisements = mock(AdvertisementRepository.class);
        settings = mock(AdvertisementDisplaySettingsRepository.class);
        creatives = mock(AdvertisementCreativeRepository.class);
        packages = mock(AdvertisementPackageRepository.class);
        assets = mock(AdvertisementAssets.class);

        ad = new Advertisement();

        ad.id = id;
        ad.status = AdvertisementModel.Status.PUBLISHED;
        ad.webEnabled = true;
        ad.appEnabled = true;
        ad.titleUz = "Sinov";
        ad.titleRu = "Test";

        display = new AdvertisementDisplaySettings();

        display.advertisementId = id;
        display.homeBanner = true;
        display.homePopup = true;
        display.closeDelaySeconds = 5;

        display.popupFrequency =
            AdvertisementDisplaySettings.PopupFrequency.INTERVAL;

        display.popupIntervalMinutes = 30;

        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.UNIVERSAL;

        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.TEST_ONLY;

        display.testUserId = owner;

        when(settings.findAll())
            .thenReturn(List.of(display));

        when(settings.findById(id))
            .thenReturn(Optional.of(display));

        when(advertisements.findById(id))
            .thenReturn(Optional.of(ad));

        when(packages.existsById_AdvertisementId(id))
            .thenReturn(true);

        doReturn(List.of(metadata(UNIVERSAL, hash))).when(packages).findMetadataByAdvertisementId(id);

        service = new AdvertisementStorefrontService(
            advertisements,
            settings,
            creatives,
            new AdvertisementVisibilityPolicy(),
            assets,
            packages
        );
    }

    private AdvertisementPackageRepository.Metadata metadata(
            AdvertisementPackageId.LocaleSlot locale,
            String sha256) {

        var result = mock(
            AdvertisementPackageRepository.Metadata.class
        );

        when(result.getId()).thenReturn(
            new AdvertisementPackageId(id, locale)
        );

        when(result.getSha256()).thenReturn(sha256);

        return result;
    }

    private List<AdvertisementStorefrontService.Delivery> list() {

        return service.list(
            WEB, HOME_BANNER, uz, owner
        );
    }

    @Test
    void selectedAccountReceivesPackageMetadata() {

        var result = list();

        assertEquals(1, result.size());

        var item = result.get(0);

        assertEquals(id, item.id());
        assertEquals("PACKAGE", item.format());
        assertEquals(hash, item.packageSha256());

        assertEquals(
            "/api/site/advertisements/" + id
            + "/package?channel=WEB"
            + "&placement=HOME_BANNER&language=uz",
            item.packageUrl()
        );

        assertNull(item.mediaUrl());
        assertNull(item.htmlContent());

        verifyNoInteractions(creatives, assets);
    }

    @Test
    void listingDoesNotLoadArchiveEntity() {

        assertEquals(1, list().size());

        verify(packages, never()).findById(any());
        verify(packages, never()).findAll();

        verify(packages)
            .findMetadataByAdvertisementId(id);
    }

    @Test
    void unrelatedAccountRejected() {

        assertTrue(service.list(
            WEB, HOME_BANNER, uz, stranger
        ).isEmpty());

        verifyNoInteractions(packages, creatives, assets);
    }

    @Test
    void guestRejected() {

        assertTrue(service.list(
            WEB, HOME_BANNER, uz, null
        ).isEmpty());

        verifyNoInteractions(packages, creatives, assets);
    }

    @Test
    void publicPackageRejected() {

        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.ALL_USERS;

        assertTrue(list().isEmpty());

        verifyNoInteractions(creatives, assets);
    }

    @Test
    void disabledAudienceRejected() {

        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.DISABLED;

        assertTrue(list().isEmpty());

        verifyNoInteractions(packages, creatives, assets);
    }

    @Test
    void localizedPackagesUseExactLanguage() {

        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        String russianHash = "b".repeat(64);

        doReturn(List.of(
                metadata(UZ, hash),
                metadata(RU, russianHash)
            )).when(packages).findMetadataByAdvertisementId(id);

        var uzbek = list();

        var russian = service.list(
            APP, HOME_BANNER, ru, owner
        );

        assertEquals(1, uzbek.size());
        assertEquals(1, russian.size());

        assertEquals(hash, uzbek.get(0).packageSha256());

        assertEquals(
            russianHash,
            russian.get(0).packageSha256()
        );

        assertEquals("Test", russian.get(0).title());

        assertTrue(
            russian.get(0).packageUrl()
                .contains("channel=APP")
        );

        assertTrue(
            russian.get(0).packageUrl()
                .endsWith("language=ru")
        );
    }

    @Test
    void missingLocaleNeverFallsBack() {

        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        doReturn(List.of(
                metadata(UNIVERSAL, hash),
                metadata(RU, hash)
            )).when(packages).findMetadataByAdvertisementId(id);

        assertTrue(list().isEmpty());

        verifyNoInteractions(creatives, assets);
    }

    @Test
    void invalidHashRejected() {

        doReturn(List.of(
                metadata(UNIVERSAL, "invalid")
            )).when(packages).findMetadataByAdvertisementId(id);

        assertTrue(list().isEmpty());

        verifyNoInteractions(creatives, assets);
    }

    @Test
    void missingMetadataRejected() {

        doReturn(List.of()).when(packages).findMetadataByAdvertisementId(id);

        assertTrue(list().isEmpty());

        verifyNoInteractions(creatives, assets);
    }

    @Test
    void pausedAdvertisementRejected() {

        ad.status = AdvertisementModel.Status.PAUSED;

        assertTrue(list().isEmpty());

        verifyNoInteractions(packages, creatives, assets);
    }

    @Test
    void draftAdvertisementRejected() {

        ad.status = AdvertisementModel.Status.DRAFT;

        assertTrue(list().isEmpty());

        verifyNoInteractions(packages, creatives, assets);
    }

    @Test
    void expiredAdvertisementRejected() {

        ad.endsAt = Instant.now().minusSeconds(60);

        assertTrue(list().isEmpty());

        verifyNoInteractions(packages, creatives, assets);
    }

    @Test
    void disabledChannelAndPlacementRejected() {

        ad.appEnabled = false;

        assertTrue(service.list(
            APP, HOME_BANNER, ru, owner
        ).isEmpty());

        assertTrue(service.list(
            WEB, SEARCH_RESULTS, uz, owner
        ).isEmpty());

        verifyNoInteractions(packages, creatives, assets);
    }

    @Test
    void legacyMediaEndpointRejectsPackage() {

        assertThrows(AuthException.class, () ->
            service.media(
                id, WEB, HOME_BANNER, uz, owner
            )
        );

        verifyNoInteractions(creatives, assets);
    }

    @Test
    void popupSettingsPreserved() {

        var result = service.list(
            APP, HOME_POPUP, ru, owner
        );

        assertEquals(1, result.size());

        var item = result.get(0);

        assertEquals("PACKAGE", item.format());
        assertEquals(5, item.closeDelaySeconds());
        assertEquals("INTERVAL", item.popupFrequency());
        assertEquals(30, item.popupIntervalMinutes());

        assertTrue(
            item.packageUrl()
                .contains("placement=HOME_POPUP")
        );

        assertNull(item.htmlContent());
        assertNull(item.mediaUrl());
    }
}