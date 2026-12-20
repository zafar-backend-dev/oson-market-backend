package uz.osonmarket.advertising.admin;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ResponseEntity;

import uz.osonmarket.auth.api.AuthException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static uz.osonmarket.advertising.admin.AdvertisementModel.Channel.*;
import static uz.osonmarket.advertising.admin.AdvertisementVisibilityPolicy.Placement.*;
import static uz.osonmarket.advertising.admin.AdvertisementStorefrontService.Language.*;

class AdvertisementStorefrontSecurityTest {

    private final UUID id = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();
    private final UUID mediaId = UUID.randomUUID();

    private AdvertisementRepository advertisements;
    private AdvertisementDisplaySettingsRepository settings;
    private AdvertisementCreativeRepository creatives;
    private AdvertisementAssets assets;
    private AdvertisementPackageRepository packages;

    private Advertisement ad;
    private AdvertisementDisplaySettings display;
    private AdvertisementCreative creative;
    private AdvertisementStorefrontService service;

    @BeforeEach
    void setup() {
        advertisements = mock(AdvertisementRepository.class);
        settings = mock(AdvertisementDisplaySettingsRepository.class);
        creatives = mock(AdvertisementCreativeRepository.class);
        assets = mock(AdvertisementAssets.class);
        packages = mock(AdvertisementPackageRepository.class);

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
        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.TEST_ONLY;
        display.testUserId = owner;

        creative = new AdvertisementCreative();
        creative.advertisementId = id;
        creative.locale =
            AdvertisementCreative.LocaleSlot.UNIVERSAL;
        creative.format =
            AdvertisementCreative.Format.IMAGE;
        creative.mediaId = mediaId;

        when(settings.findAll())
            .thenReturn(List.of(display));

        when(settings.findById(id))
            .thenReturn(Optional.of(display));

        when(advertisements.findById(id))
            .thenReturn(Optional.of(ad));

        when(creatives.findByAdvertisementIdAndLocale(
            id, AdvertisementCreative.LocaleSlot.UNIVERSAL
        )).thenReturn(Optional.of(creative));

        service = new AdvertisementStorefrontService(
            advertisements,
            settings,
            creatives,
            new AdvertisementVisibilityPolicy(),
            assets,
            packages
        );
    }

    @Test
    void selectedAccountReceivesImage() {
        var result = service.list(
            WEB, HOME_BANNER, uz, owner
        );

        assertEquals(1, result.size());
        assertEquals("IMAGE", result.get(0).format());
        assertNull(result.get(0).htmlContent());
        assertNotNull(result.get(0).mediaUrl());
    }

    @Test
    void otherAccountCannotSeeTestAdvertisement() {
        assertTrue(service.list(
            WEB, HOME_BANNER, uz, stranger
        ).isEmpty());
    }

    @Test
    void guestCannotSeeTestAdvertisement() {
        assertTrue(service.list(
            WEB, HOME_BANNER, uz, null
        ).isEmpty());
    }

    @Test
    void disabledAdvertisementIsHidden() {
        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.DISABLED;

        assertTrue(service.list(
            WEB, HOME_BANNER, uz, owner
        ).isEmpty());
    }

    @Test
    void unsafeHtmlIsBlockedEvenForSelectedAccount() {
        creative.format =
            AdvertisementCreative.Format.HTML;
        creative.mediaId = null;
        creative.htmlContent =
            "<script>alert(1)</script>";

        assertTrue(service.list(
            WEB, HOME_BANNER, uz, owner
        ).isEmpty());
    }

    @Test
    void publicHtmlIsAlsoBlocked() {
        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.ALL_USERS;

        creative.format =
            AdvertisementCreative.Format.HTML;
        creative.mediaId = null;
        creative.htmlContent = "<div>Advertisement</div>";

        assertTrue(service.list(
            APP, HOME_BANNER, ru, null
        ).isEmpty());
    }

    @Test
    void otherAccountCannotDownloadMedia() {
        assertThrows(AuthException.class, () ->
            service.media(
                id, WEB, HOME_BANNER, uz, stranger
            )
        );

        verifyNoInteractions(assets);
    }

    @Test
    void guestCannotDownloadTestMedia() {
        assertThrows(AuthException.class, () ->
            service.media(
                id, WEB, HOME_BANNER, uz, null
            )
        );

        verifyNoInteractions(assets);
    }

    @Test
    void disabledChannelCannotDownloadMedia() {
        ad.appEnabled = false;

        assertThrows(AuthException.class, () ->
            service.media(
                id, APP, HOME_BANNER, uz, owner
            )
        );

        verifyNoInteractions(assets);
    }

    @Test
    void disabledPlacementCannotDownloadMedia() {
        assertThrows(AuthException.class, () ->
            service.media(
                id, WEB, SEARCH_RESULTS, uz, owner
            )
        );

        verifyNoInteractions(assets);
    }

    @Test
    void incorrectMediaTypeIsRejected() {
        when(assets.metadata(id, mediaId))
            .thenReturn(new AdvertisementModel.Media(
                mediaId,
                "test.mp4",
                "video/mp4",
                3L,
                "/test"
            ));

        assertThrows(AuthException.class, () ->
            service.media(
                id, WEB, HOME_BANNER, uz, owner
            )
        );

        verify(assets, never()).read(any(), any());
    }

    @Test
    void authorizedMediaUsesNoStoreAndNosniff() {
        when(assets.metadata(id, mediaId))
            .thenReturn(new AdvertisementModel.Media(
                mediaId,
                "test.png",
                "image/png",
                3L,
                "/test"
            ));

        when(assets.read(id, mediaId))
            .thenReturn(ResponseEntity.ok().body(
                new ByteArrayResource(
                    new byte[] {1, 2, 3}
                )
            ));

        var response = service.media(
            id, WEB, HOME_BANNER, uz, owner
        );

        assertEquals(200, response.getStatusCode().value());
        assertEquals(
            "no-store",
            response.getHeaders().getCacheControl()
        );
        assertEquals(
            "nosniff",
            response.getHeaders().getFirst(
                "X-Content-Type-Options"
            )
        );
        assertEquals(
            "Authorization",
            response.getHeaders().getFirst("Vary")
        );
        assertEquals(
            "image/png",
            response.getHeaders().getContentType().toString()
        );
    }

    private void useHtml(String content) {
        creative.format = AdvertisementCreative.Format.HTML;
        creative.mediaId = null;
        creative.htmlContent = content;
    }

    @Test
    void selectedAccountReceivesHtmlOnWebsite() {
        useHtml("<div>Oson Market</div>");

        var result = service.list(
            WEB, HOME_BANNER, uz, owner
        );

        assertEquals(1, result.size());
        assertEquals("HTML", result.get(0).format());
        assertNull(result.get(0).mediaUrl());
        assertNotNull(result.get(0).htmlContent());
        assertTrue(result.get(0).htmlContent()
            .contains("Oson Market"));

        verifyNoInteractions(assets);
    }

    @Test
    void selectedAccountReceivesHtmlOnAndroid() {
        useHtml("<div>Android banner</div>");

        var result = service.list(
            APP, HOME_BANNER, ru, owner
        );

        assertEquals(1, result.size());
        assertEquals("HTML", result.get(0).format());
        assertNull(result.get(0).mediaUrl());
    }

    @Test
    void strangerCannotReceiveHtml() {
        useHtml("<div>Private banner</div>");

        assertTrue(service.list(
            WEB, HOME_BANNER, uz, stranger
        ).isEmpty());

        assertTrue(service.list(
            APP, HOME_BANNER, ru, stranger
        ).isEmpty());
    }

    @Test
    void anonymousUserCannotReceiveHtml() {
        useHtml("<div>Private banner</div>");

        assertTrue(service.list(
            WEB, HOME_BANNER, uz, null
        ).isEmpty());

        assertTrue(service.list(
            APP, HOME_BANNER, ru, null
        ).isEmpty());
    }

    @Test
    void publicHtmlBlockedForAuthenticatedAccount() {
        useHtml("<div>Public banner</div>");

        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.ALL_USERS;

        assertTrue(service.list(
            WEB, HOME_BANNER, uz, owner
        ).isEmpty());
    }

    @Test
    void disabledHtmlAudienceIsHidden() {
        useHtml("<div>Banner</div>");

        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.DISABLED;

        assertTrue(service.list(
            WEB, HOME_BANNER, uz, owner
        ).isEmpty());
    }

    @Test
    void missingTestAccountBlocksHtml() {
        useHtml("<div>Banner</div>");
        display.testUserId = null;

        assertTrue(service.list(
            WEB, HOME_BANNER, uz, owner
        ).isEmpty());
    }

    @Test
    void pausedHtmlAdvertisementIsHidden() {
        useHtml("<div>Banner</div>");
        ad.status = AdvertisementModel.Status.PAUSED;

        assertTrue(service.list(
            WEB, HOME_BANNER, uz, owner
        ).isEmpty());
    }

    @Test
    void expiredHtmlAdvertisementIsHidden() {
        useHtml("<div>Banner</div>");

        ad.endsAt = java.time.Instant.now()
            .minusSeconds(60);

        assertTrue(service.list(
            WEB, HOME_BANNER, uz, owner
        ).isEmpty());
    }

    @Test
    void futureHtmlAdvertisementIsHidden() {
        useHtml("<div>Banner</div>");

        ad.startsAt = java.time.Instant.now()
            .plusSeconds(3600);

        assertTrue(service.list(
            WEB, HOME_BANNER, uz, owner
        ).isEmpty());
    }

    @Test
    void disabledAndroidChannelBlocksHtml() {
        useHtml("<div>Banner</div>");
        ad.appEnabled = false;

        assertTrue(service.list(
            APP, HOME_BANNER, uz, owner
        ).isEmpty());
    }

    @Test
    void disabledPlacementBlocksHtml() {
        useHtml("<div>Banner</div>");

        assertTrue(service.list(
            WEB, SEARCH_RESULTS, uz, owner
        ).isEmpty());
    }

    @Test
    void externalCssBlocksHtmlDelivery() {
        useHtml(
            "<style>div{background:"
            + "url(https://example.com/a.png)}"
            + "</style><div>Banner</div>"
        );

        assertTrue(service.list(
            WEB, HOME_BANNER, uz, owner
        ).isEmpty());
    }

    @Test
    void htmlWithMediaReferenceIsRejected() {
        useHtml("<div>Banner</div>");
        creative.mediaId = mediaId;

        assertTrue(service.list(
            WEB, HOME_BANNER, uz, owner
        ).isEmpty());
    }

    @Test
    void htmlCannotUseBinaryMediaEndpoint() {
        useHtml("<div>Banner</div>");

        assertThrows(AuthException.class, () ->
            service.media(
                id, WEB, HOME_BANNER, uz, owner
            )
        );

        verifyNoInteractions(assets);
    }

    @Test
    void localizedHtmlUsesCorrectLanguage() {
        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        useHtml("<div>Uzbek banner</div>");
        creative.locale =
            AdvertisementCreative.LocaleSlot.UZ;

        var russian = new AdvertisementCreative();

        russian.advertisementId = id;
        russian.locale =
            AdvertisementCreative.LocaleSlot.RU;
        russian.format =
            AdvertisementCreative.Format.HTML;
        russian.htmlContent =
            "<div>Russian banner</div>";

        when(creatives.findByAdvertisementIdAndLocale(
            id, AdvertisementCreative.LocaleSlot.UZ
        )).thenReturn(Optional.of(creative));

        when(creatives.findByAdvertisementIdAndLocale(
            id, AdvertisementCreative.LocaleSlot.RU
        )).thenReturn(Optional.of(russian));

        var uzbekResult = service.list(
            WEB, HOME_BANNER, uz, owner
        );

        var russianResult = service.list(
            APP, HOME_BANNER, ru, owner
        );

        assertEquals(1, uzbekResult.size());
        assertEquals(1, russianResult.size());

        assertTrue(uzbekResult.get(0).htmlContent()
            .contains("Uzbek banner"));

        assertTrue(russianResult.get(0).htmlContent()
            .contains("Russian banner"));

        assertFalse(russianResult.get(0).htmlContent()
            .contains("Uzbek banner"));
    }
}
