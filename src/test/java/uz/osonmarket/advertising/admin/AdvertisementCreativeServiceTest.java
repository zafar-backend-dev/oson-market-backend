package uz.osonmarket.advertising.admin;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.auth.persistence.AuthLocks;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static uz.osonmarket.advertising.admin.AdvertisementCreativeDto.*;

class AdvertisementCreativeServiceTest {

    private final UUID id = UUID.randomUUID();

    private AdvertisementRepository advertisements;
    private AdvertisementCreativeRepository creatives;
    private AdvertisementDisplaySettingsRepository settings;
    private AdvertisementAssets assets;
    private AuthLocks locks;

    private AdvertisementCreativeService service;
    private Advertisement ad;
    private AdvertisementDisplaySettings display;

    @BeforeEach
    void setup() {
        advertisements = mock(AdvertisementRepository.class);
        creatives = mock(AdvertisementCreativeRepository.class);
        settings = mock(AdvertisementDisplaySettingsRepository.class);
        assets = mock(AdvertisementAssets.class);
        locks = mock(AuthLocks.class);

        service = new AdvertisementCreativeService(
            advertisements, creatives, settings, assets, locks
        );

        ad = new Advertisement();
        ad.id = id;
        ad.status = AdvertisementModel.Status.DRAFT;

        display = new AdvertisementDisplaySettings();
        display.advertisementId = id;

        when(advertisements.findById(id))
            .thenReturn(Optional.of(ad));

        when(settings.findById(id))
            .thenReturn(Optional.of(display));

        when(creatives.save(any(AdvertisementCreative.class)))
            .thenAnswer(call -> call.getArgument(0));
    }

    private Input html(LocaleSlot locale, String content) {
        return new Input(locale, Format.HTML, content);
    }

    @Test
    void universalHtmlAccepted() {
        var result = service.save(
            id, html(LocaleSlot.UNIVERSAL, "<h1>Oson Market</h1>"), null
        );

        assertEquals(Format.HTML, result.format());
        assertEquals(LocaleSlot.UNIVERSAL, result.locale());
        assertEquals(AdvertisementHtmlPolicy.normalizeHtml("<h1>Oson Market</h1>"), result.htmlContent());
        assertNull(result.media());
        verify(locks).lock("advertisement:" + id);
    }

    @Test
    void localizedUzAccepted() {
        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        var result = service.save(
            id, html(LocaleSlot.UZ, "<h1>Chegirma</h1>"), null
        );

        assertEquals(LocaleSlot.UZ, result.locale());
    }

    @Test
    void localizedRuAccepted() {
        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        var result = service.save(
            id, html(LocaleSlot.RU, "<h1>Sale</h1>"), null
        );

        assertEquals(LocaleSlot.RU, result.locale());
    }

    @Test
    void universalModeRejectsUzSlot() {
        assertThrows(AuthException.class, () ->
            service.save(id, html(LocaleSlot.UZ, "<p>Ad</p>"), null)
        );
        verify(creatives, never()).save(any());
    }

    @Test
    void localizedModeRejectsUniversalSlot() {
        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        assertThrows(AuthException.class, () ->
            service.save(id, html(LocaleSlot.UNIVERSAL, "<p>Ad</p>"), null)
        );
    }

    @Test
    void emptyHtmlRejected() {
        assertThrows(AuthException.class, () ->
            service.save(id, html(LocaleSlot.UNIVERSAL, " "), null)
        );
    }

    @Test
    void oversizedHtmlRejected() {
        assertThrows(AuthException.class, () ->
            service.save(
                id, html(LocaleSlot.UNIVERSAL, "a".repeat(262145)), null
            )
        );
    }

    @Test
    void oversizedUtf8HtmlRejected() {
        assertThrows(AuthException.class, () ->
            service.save(
                id, html(LocaleSlot.UNIVERSAL, "\u00E9".repeat(131073)), null
            )
        );
    }

    @Test
    void nullByteRejected() {
        assertThrows(AuthException.class, () ->
            service.save(id, html(LocaleSlot.UNIVERSAL, "a\0b"), null)
        );
    }

    @Test
    void htmlWithFileRejected() {
        var file = new MockMultipartFile(
            "file", "test.png", "image/png", new byte[]{1}
        );

        assertThrows(AuthException.class, () ->
            service.save(id, html(LocaleSlot.UNIVERSAL, "<p>Ad</p>"), file)
        );
    }

    @Test
    void imageWithoutFileRejected() {
        assertThrows(AuthException.class, () ->
            service.save(
                id, new Input(LocaleSlot.UNIVERSAL, Format.IMAGE, null), null
            )
        );
    }

    @Test
    void videoWithoutFileRejected() {
        assertThrows(AuthException.class, () ->
            service.save(
                id, new Input(LocaleSlot.UNIVERSAL, Format.VIDEO, null), null
            )
        );
    }

    @Test
    void publishedAdvertisementCannotBeEdited() {
        ad.status = AdvertisementModel.Status.PUBLISHED;

        assertThrows(AuthException.class, () ->
            service.save(id, html(LocaleSlot.UNIVERSAL, "<p>Ad</p>"), null)
        );
    }

    @Test
    void archivedAdvertisementCannotBeEdited() {
        ad.status = AdvertisementModel.Status.ARCHIVED;

        assertThrows(AuthException.class, () ->
            service.save(id, html(LocaleSlot.UNIVERSAL, "<p>Ad</p>"), null)
        );
    }

    @Test
    void draftWithSelectedAudienceCanBeEdited() {
        UUID selectedUser = UUID.randomUUID();

        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.TEST_ONLY;

        display.testUserId = selectedUser;

        var result = service.save(
            id, html(LocaleSlot.UNIVERSAL, "<p>Updated</p>"), null
        );

        assertEquals(AdvertisementHtmlPolicy.normalizeHtml("<p>Updated</p>"), result.htmlContent());

        assertEquals(
            AdvertisementDisplaySettings.AudienceMode.TEST_ONLY,
            display.audienceMode
        );

        assertEquals(selectedUser, display.testUserId);

        verify(creatives).save(any(AdvertisementCreative.class));
        verify(settings, never()).save(any());
    }

    @Test
    void pausedWithSelectedAudienceCanBeEdited() {
        ad.status = AdvertisementModel.Status.PAUSED;

        UUID selectedUser = UUID.randomUUID();

        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.TEST_ONLY;

        display.testUserId = selectedUser;

        var result = service.save(
            id, html(LocaleSlot.UNIVERSAL, "<p>Updated</p>"), null
        );

        assertEquals(AdvertisementHtmlPolicy.normalizeHtml("<p>Updated</p>"), result.htmlContent());
        assertEquals(selectedUser, display.testUserId);

        assertEquals(
            AdvertisementDisplaySettings.AudienceMode.TEST_ONLY,
            display.audienceMode
        );

        assertEquals(AdvertisementModel.Status.PAUSED, ad.status);

        verify(creatives).save(any(AdvertisementCreative.class));
        verify(settings, never()).save(any());
    }

    @Test
    void publishedWithSelectedAudienceCannotBeEdited() {
        ad.status = AdvertisementModel.Status.PUBLISHED;

        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.TEST_ONLY;

        display.testUserId = UUID.randomUUID();

        assertThrows(AuthException.class, () ->
            service.save(
                id, html(LocaleSlot.UNIVERSAL, "<p>Ad</p>"), null
            )
        );

        verify(creatives, never()).save(any());
    }

    @Test
    void archivedWithSelectedAudienceCannotBeEdited() {
        ad.status = AdvertisementModel.Status.ARCHIVED;

        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.TEST_ONLY;

        display.testUserId = UUID.randomUUID();

        assertThrows(AuthException.class, () ->
            service.save(
                id, html(LocaleSlot.UNIVERSAL, "<p>Ad</p>"), null
            )
        );

        verify(creatives, never()).save(any());
    }

    @Test
    void missingSettingsRejected() {
        when(settings.findById(id)).thenReturn(Optional.empty());

        assertThrows(AuthException.class, () ->
            service.save(id, html(LocaleSlot.UNIVERSAL, "<p>Ad</p>"), null)
        );
    }

    @Test
    void missingAdvertisementRejected() {
        when(advertisements.findById(id)).thenReturn(Optional.empty());

        assertThrows(AuthException.class, () ->
            service.save(id, html(LocaleSlot.UNIVERSAL, "<p>Ad</p>"), null)
        );
    }

    @Test
    void pausedAdvertisementCanBeEdited() {
        ad.status = AdvertisementModel.Status.PAUSED;

        assertDoesNotThrow(() ->
            service.save(id, html(LocaleSlot.UNIVERSAL, "<p>Ad</p>"), null)
        );
    }

    @Test
    void savesNormalizedHtmlWithoutMetadata() {
        String html = "<!DOCTYPE html><html lang='uz'>"
            + "<head><meta charset='UTF-8'>"
            + "<title>Banner</title></head>"
            + "<body><!-- comment -->"
            + "<div>Oson Market</div></body></html>";

        var result = service.save(
            id, html(LocaleSlot.UNIVERSAL, html), null
        );

        assertEquals(
            AdvertisementHtmlPolicy.normalizeHtml(html),
            result.htmlContent()
        );

        assertFalse(result.htmlContent().contains("<meta"));
        assertFalse(result.htmlContent().contains("<!--"));

        verify(creatives).save(argThat(item ->
            result.htmlContent().equals(item.htmlContent)
            && item.mediaId == null
        ));
    }

    @Test
    void rejectsScriptBeforeSaving() {
        assertThrows(AuthException.class, () ->
            service.save(
                id,
                html(LocaleSlot.UNIVERSAL,
                    "<script>alert(1)</script>"),
                null
            )
        );

        verify(creatives, never()).save(any());
    }

    @Test
    void rejectsExternalCssBeforeSaving() {
        assertThrows(AuthException.class, () ->
            service.save(
                id,
                html(LocaleSlot.UNIVERSAL,
                    "<style>.banner{background:"
                    + "url(https://example.com/a.png)}</style>"
                    + "<div class='banner'>Banner</div>"),
                null
            )
        );

        verify(creatives, never()).save(any());
    }

    @Test
    void rejectsMetaRedirectBeforeSaving() {
        assertThrows(AuthException.class, () ->
            service.save(
                id,
                html(LocaleSlot.UNIVERSAL,
                    "<meta http-equiv='refresh' "
                    + "content='0;url=https://example.com'>"),
                null
            )
        );

        verify(creatives, never()).save(any());
    }

    @Test
    void rejectsEventHandlerBeforeSaving() {
        assertThrows(AuthException.class, () ->
            service.save(
                id,
                html(LocaleSlot.UNIVERSAL,
                    "<div onclick='alert(1)'>Banner</div>"),
                null
            )
        );

        verify(creatives, never()).save(any());
    }

    @Test
    void savesSafeAnimatedHtml() {
        String html = "<style>"
            + "@keyframes fade{from{opacity:0}to{opacity:1}}"
            + ".banner{animation:fade 1s ease;"
            + "background:linear-gradient(90deg,green,blue)}"
            + "</style><div class='banner'>Banner</div>";

        var result = service.save(
            id, html(LocaleSlot.UNIVERSAL, html), null
        );

        assertTrue(result.htmlContent().contains("@keyframes"));
        assertTrue(result.htmlContent().contains("linear-gradient"));

        verify(creatives).save(any(AdvertisementCreative.class));
    }

    @Test
    void savesNormalizedLocalizedRussianHtml() {
        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        var result = service.save(
            id,
            html(LocaleSlot.RU,
                "<div lang='ru'>Скидка 50%</div>"),
            null
        );

        assertEquals(LocaleSlot.RU, result.locale());
        assertTrue(result.htmlContent().contains("Скидка 50%"));

        verify(creatives).save(any(AdvertisementCreative.class));
    }

    @Test
    void rejectsUnsafeHtmlForPausedAdvertisement() {
        ad.status = AdvertisementModel.Status.PAUSED;

        assertThrows(AuthException.class, () ->
            service.save(
                id,
                html(LocaleSlot.UNIVERSAL,
                    "<iframe src='https://example.com'></iframe>"),
                null
            )
        );

        verify(creatives, never()).save(any());
    }
}
