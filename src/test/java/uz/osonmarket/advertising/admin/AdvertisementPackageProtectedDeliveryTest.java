package uz.osonmarket.advertising.admin;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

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

class AdvertisementPackageProtectedDeliveryTest {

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

        available(LocaleSlot.UNIVERSAL);
    }

    private PreviewPackage preview(LocaleSlot locale) {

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
                true
            ),
            Map.of()
        );
    }

    private void available(LocaleSlot locale) {

        when(packages.existsById(
            new AdvertisementPackageId(id, locale)
        )).thenReturn(true);

        when(preparation.preparePreview(id, locale))
            .thenReturn(preview(locale));
    }

    private boolean deliver(
            AdvertisementPackageDeliveryService.ContentWriter writer)
            throws IOException {

        return service.deliverProtected(
            id,
            Channel.WEB,
            Placement.HOME_BANNER,
            Language.uz,
            user,
            writer
        );
    }

    @Test
    void authorizedUserReceivesContent() throws Exception {

        var result = new AtomicReference<
            AdvertisementPackageDeliveryService.Content>();

        assertTrue(deliver(result::set));

        var content = result.get();

        assertNotNull(content);
        assertEquals(id, content.advertisementId());
        assertEquals(LocaleSlot.UNIVERSAL, content.locale());
        assertEquals(hash, content.sha256());
        assertFalse(content.javaScriptEnabled());

        assertTrue(
            content.html().contains("Oson Market ZIP")
        );

        assertTrue(
            content.html().contains("Content-Security-Policy")
        );
    }

    @Test
    void guestRejected() throws Exception {

        assertFalse(service.deliverProtected(
            id,
            Channel.WEB,
            Placement.HOME_BANNER,
            Language.uz,
            null,
            content -> fail("Guest received content")
        ));

        verifyNoInteractions(preparation);
    }

    @Test
    void differentUserRejected() throws Exception {

        assertFalse(service.deliverProtected(
            id,
            Channel.WEB,
            Placement.HOME_BANNER,
            Language.uz,
            UUID.randomUUID(),
            content -> fail("Wrong user received content")
        ));

        verifyNoInteractions(preparation);
    }

    @Test
    void publicAudienceRejected() throws Exception {

        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.ALL_USERS;

        assertFalse(deliver(
            content -> fail("Public delivery allowed")
        ));

        verifyNoInteractions(preparation);
    }

    @Test
    void draftRejected() throws Exception {

        ad.status = Status.DRAFT;

        assertFalse(deliver(
            content -> fail("Draft delivered")
        ));

        verifyNoInteractions(preparation);
    }

    @Test
    void pauseDuringPreparationPreventsWriting()
            throws Exception {

        when(preparation.preparePreview(
            id, LocaleSlot.UNIVERSAL
        )).thenAnswer(invocation -> {

            ad.status = Status.PAUSED;

            return preview(LocaleSlot.UNIVERSAL);
        });

        assertFalse(deliver(
            content -> fail("Paused advertisement delivered")
        ));

        assertEquals("OK", guard.execute(() -> "OK"));
    }

    @Test
    void audienceChangePreventsWriting() throws Exception {

        when(preparation.preparePreview(
            id, LocaleSlot.UNIVERSAL
        )).thenAnswer(invocation -> {

            display.testUserId = UUID.randomUUID();

            return preview(LocaleSlot.UNIVERSAL);
        });

        assertFalse(deliver(
            content -> fail("Changed audience ignored")
        ));

        assertEquals("OK", guard.execute(() -> "OK"));
    }

    @Test
    void invalidPackageRejected() throws Exception {

        when(preparation.preparePreview(
            id, LocaleSlot.UNIVERSAL
        )).thenThrow(new IllegalArgumentException(
            "Invalid package"
        ));

        assertFalse(deliver(
            content -> fail("Invalid package delivered")
        ));

        assertEquals("OK", guard.execute(() -> "OK"));
    }

    @Test
    void writerIOExceptionReleasesPermit() throws Exception {

        assertThrows(IOException.class, () ->
            deliver(content -> {
                throw new IOException("Disconnected");
            })
        );

        assertTrue(deliver(content ->
            assertNotNull(content)
        ));
    }

    @Test
    void busyGuardRejectsDelivery() {

        guard.execute(() -> {

            assertThrows(
                AdvertisementPackagePreviewGuard
                    .PreviewBusyException.class,
                () -> deliver(
                    content -> fail("Busy guard bypassed")
                )
            );

            return null;
        });

        verifyNoInteractions(preparation);
    }

    @Test
    void localizedRussianDelivery() throws Exception {

        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        available(LocaleSlot.RU);

        assertTrue(service.deliverProtected(
            id,
            Channel.APP,
            Placement.HOME_BANNER,
            Language.ru,
            user,
            content -> {
                assertEquals(LocaleSlot.RU, content.locale());
                assertFalse(content.javaScriptEnabled());
            }
        ));

        verify(preparation).preparePreview(id, LocaleSlot.RU);

        verify(preparation, never())
            .preparePreview(id, LocaleSlot.UNIVERSAL);
    }

    @Test
    void parallelRequestsBlockedWhileWriterActive()
            throws Exception {

        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);

        var executor = Executors.newSingleThreadExecutor();

        try {

            var first = executor.submit(() ->
                deliver(content -> {

                    entered.countDown();

                    try {
                        if (!release.await(
                            5, TimeUnit.SECONDS
                        )) {
                            throw new IOException("Timeout");
                        }
                    }
                    catch (InterruptedException error) {

                        Thread.currentThread().interrupt();

                        throw new IOException(error);
                    }
                })
            );

            assertTrue(
                entered.await(5, TimeUnit.SECONDS)
            );

            assertThrows(
                AdvertisementPackagePreviewGuard
                    .PreviewBusyException.class,
                () -> deliver(
                    content -> fail("Parallel USER delivery")
                )
            );

            assertThrows(
                AdvertisementPackagePreviewGuard
                    .PreviewBusyException.class,
                () -> guard.execute(() -> "ADMIN preview")
            );

            release.countDown();

            assertTrue(first.get(5, TimeUnit.SECONDS));

            assertTrue(deliver(content ->
                assertNotNull(content)
            ));
        }
        finally {
            release.countDown();
            executor.shutdownNow();
        }
    }
}