package uz.osonmarket.advertising.admin;

import java.util.List;
import java.util.Map;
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
import uz.osonmarket.advertising.admin.AdvertisementPackageId.LocaleSlot;
import uz.osonmarket.advertising.admin.AdvertisementPackagePreparationService.PreparedPackage;
import uz.osonmarket.advertising.admin.AdvertisementPackagePreparationService.PreviewPackage;

class AdvertisementPackageDeliverySuccessTest {

    private final UUID id = UUID.randomUUID();
    private final UUID user = UUID.randomUUID();

    private final String hash = "a".repeat(64);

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

        guard = new AdvertisementPackagePreviewGuard();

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

    private PreviewPackage preview(
            LocaleSlot locale,
            boolean containsJavaScript) {

        String html =
            "<html><body><h1>Oson Market ZIP</h1>"
            + "<button>Open</button></body></html>";

        return new PreviewPackage(
            new PreparedPackage(
                id,
                locale,
                hash,
                html,
                List.of(),
                html.length(),
                containsJavaScript
            ),
            Map.of()
        );
    }

    private void available(LocaleSlot locale) {

        when(packages.existsById(
            new AdvertisementPackageId(id, locale)
        )).thenReturn(true);

        when(preparation.preparePreview(id, locale))
            .thenReturn(preview(locale, false));
    }

    private AdvertisementPackageDeliveryService.Content
            deliver(Channel channel, Language language) {

        return service.prepare(
            id, channel, Placement.HOME_BANNER,
            language, user
        );
    }

    private void verifyContent(
            AdvertisementPackageDeliveryService.Content result,
            LocaleSlot locale) {

        assertNotNull(result);
        assertEquals(id, result.advertisementId());
        assertEquals(locale, result.locale());
        assertEquals(hash, result.sha256());
        assertFalse(result.javaScriptEnabled());

        assertTrue(result.html().contains("Oson Market ZIP"));
        assertTrue(result.html().contains("Content-Security-Policy"));
        assertTrue(result.html().contains("script-src 'none'"));
        assertFalse(result.html().contains("<script"));
    }

    @Test
    void universalWebsiteUzbek() {
        available(LocaleSlot.UNIVERSAL);

        verifyContent(
            deliver(Channel.WEB, Language.uz),
            LocaleSlot.UNIVERSAL
        );
    }

    @Test
    void universalWebsiteRussian() {
        available(LocaleSlot.UNIVERSAL);

        verifyContent(
            deliver(Channel.WEB, Language.ru),
            LocaleSlot.UNIVERSAL
        );
    }

    @Test
    void universalAndroidUzbek() {
        available(LocaleSlot.UNIVERSAL);

        verifyContent(
            deliver(Channel.APP, Language.uz),
            LocaleSlot.UNIVERSAL
        );
    }

    @Test
    void universalAndroidRussian() {
        available(LocaleSlot.UNIVERSAL);

        verifyContent(
            deliver(Channel.APP, Language.ru),
            LocaleSlot.UNIVERSAL
        );
    }

    @Test
    void localizedUzbek() {

        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        available(LocaleSlot.UZ);

        verifyContent(
            deliver(Channel.WEB, Language.uz),
            LocaleSlot.UZ
        );

        verify(preparation).preparePreview(id, LocaleSlot.UZ);
    }

    @Test
    void localizedRussian() {

        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        available(LocaleSlot.RU);

        verifyContent(
            deliver(Channel.APP, Language.ru),
            LocaleSlot.RU
        );

        verify(preparation).preparePreview(id, LocaleSlot.RU);
    }

    @Test
    void javaScriptRemainsDisabled() {

        available(LocaleSlot.UNIVERSAL);

        when(preparation.preparePreview(
            id, LocaleSlot.UNIVERSAL
        )).thenReturn(
            preview(LocaleSlot.UNIVERSAL, true)
        );

        verifyContent(
            deliver(Channel.WEB, Language.uz),
            LocaleSlot.UNIVERSAL
        );
    }

    @Test
    void invalidPackageRejected() {

        available(LocaleSlot.UNIVERSAL);

        when(preparation.preparePreview(
            id, LocaleSlot.UNIVERSAL
        )).thenThrow(
            new IllegalArgumentException("Invalid package")
        );

        assertNull(deliver(Channel.WEB, Language.uz));
    }

    @Test
    void pausedDuringPreparationRejected() {

        available(LocaleSlot.UNIVERSAL);

        when(preparation.preparePreview(
            id, LocaleSlot.UNIVERSAL
        )).thenAnswer(call -> {
            ad.status = Status.PAUSED;
            return preview(LocaleSlot.UNIVERSAL, false);
        });

        assertNull(deliver(Channel.WEB, Language.uz));
    }

    @Test
    void audienceChangedDuringPreparationRejected() {

        available(LocaleSlot.UNIVERSAL);

        when(preparation.preparePreview(
            id, LocaleSlot.UNIVERSAL
        )).thenAnswer(call -> {
            display.testUserId = UUID.randomUUID();
            return preview(LocaleSlot.UNIVERSAL, false);
        });

        assertNull(deliver(Channel.WEB, Language.uz));
    }

    @Test
    void channelDisabledDuringPreparationRejected() {

        available(LocaleSlot.UNIVERSAL);

        when(preparation.preparePreview(
            id, LocaleSlot.UNIVERSAL
        )).thenAnswer(call -> {
            ad.webEnabled = false;
            return preview(LocaleSlot.UNIVERSAL, false);
        });

        assertNull(deliver(Channel.WEB, Language.uz));
    }

    @Test
    void placementDisabledDuringPreparationRejected() {

        available(LocaleSlot.UNIVERSAL);

        when(preparation.preparePreview(
            id, LocaleSlot.UNIVERSAL
        )).thenAnswer(call -> {
            display.homeBanner = false;
            return preview(LocaleSlot.UNIVERSAL, false);
        });

        assertNull(deliver(Channel.WEB, Language.uz));
    }

    @Test
    void busyGuardRejectsDelivery() {

        available(LocaleSlot.UNIVERSAL);

        guard.execute(() -> {

            assertNull(deliver(Channel.WEB, Language.uz));

            verifyNoInteractions(preparation);

            return null;
        });

        verifyContent(
            deliver(Channel.WEB, Language.uz),
            LocaleSlot.UNIVERSAL
        );
    }

    @Test
    void guardReleasedAfterInvalidPackage() {

        available(LocaleSlot.UNIVERSAL);

        when(preparation.preparePreview(
            id, LocaleSlot.UNIVERSAL
        ))
        .thenThrow(new IllegalArgumentException("Invalid"))
        .thenReturn(preview(LocaleSlot.UNIVERSAL, false));

        assertNull(deliver(Channel.WEB, Language.uz));

        verifyContent(
            deliver(Channel.WEB, Language.uz),
            LocaleSlot.UNIVERSAL
        );
    }
}