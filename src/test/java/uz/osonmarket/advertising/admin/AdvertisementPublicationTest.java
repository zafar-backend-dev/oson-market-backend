package uz.osonmarket.advertising.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import uz.osonmarket.advertising.admin.AdvertisementModel.*;
import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.auth.persistence.AuthLocks;
import uz.osonmarket.auth.persistence.UserRepository;
import uz.osonmarket.catalog.persistence.ProductRepository;
import uz.osonmarket.domain.identity.User;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdvertisementPublicationTest {

    private final UUID actor = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();
    private final UUID mediaId = UUID.randomUUID();

    private EntityManager entities;
    private AdvertisementRepository advertisements;
    private AdvertisementDisplaySettingsRepository settings;
    private AdvertisementCreativeRepository creatives;
    private AdvertisementPackageRepository packages;
    private AdvertisementDispatchRepository dispatches;
    private AdvertisementAssets assets;
    private UserRepository users;
    private AuthLocks locks;

    private AdvertisementService service;
    private Advertisement ad;
    private AdvertisementDisplaySettings display;
    private AdvertisementCreative creative;
    private User user;

    @BeforeEach
    void setup() {
        entities = mock(EntityManager.class);
        advertisements = mock(AdvertisementRepository.class);
        settings = mock(AdvertisementDisplaySettingsRepository.class);
        creatives = mock(AdvertisementCreativeRepository.class);
        packages = mock(AdvertisementPackageRepository.class);
        dispatches = mock(AdvertisementDispatchRepository.class);
        assets = mock(AdvertisementAssets.class);
        users = mock(UserRepository.class);
        locks = mock(AuthLocks.class);

        service = new AdvertisementService(
            entities,
            advertisements,
            mock(AdvertisementHistoryRepository.class),
            assets,
            locks,
            new ObjectMapper().findAndRegisterModules(),
            dispatches,
            mock(ProductRepository.class),
            settings,
            org.mockito.Mockito.mock(uz.osonmarket.catalog.persistence.CategoryRepository.class)
        , packages);

        service.createDisplay(
            new Input(
                new Translation("Test reklama", "Test"),
                new Translation("Test reklama RU", "Test"),
                Set.of(Channel.WEB, Channel.APP),
                null, null, null, 0
            ),
            actor
        );

        var adCaptor = ArgumentCaptor.forClass(
            Advertisement.class
        );

        verify(entities).persist(adCaptor.capture());
        ad = adCaptor.getValue();

        var settingsCaptor = ArgumentCaptor.forClass(
            AdvertisementDisplaySettings.class
        );

        verify(entities).persist(settingsCaptor.capture());
        display = settingsCaptor.getValue();

        display.homeBanner = true;
        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.TEST_ONLY;
        display.testUserId = target;

        user = new User();
        user.setId(target);
        user.setRole("USER");
        user.setStatus("ACTIVE");
        user.setEmailVerifiedAt(Instant.now());

        creative = new AdvertisementCreative();
        creative.format = AdvertisementCreative.Format.IMAGE;
        creative.mediaId = mediaId;

        when(advertisements.findById(ad.id))
            .thenReturn(Optional.of(ad));

        when(settings.findById(ad.id))
            .thenReturn(Optional.of(display));

        when(users.findById(target))
            .thenReturn(Optional.of(user));

        when(creatives.findByAdvertisementIdAndLocale(
            ad.id,
            AdvertisementCreative.LocaleSlot.UNIVERSAL
        )).thenReturn(Optional.of(creative));

        when(assets.metadata(ad.id, mediaId))
            .thenReturn(new Media(
                mediaId,
                "test.png",
                "image/png",
                1024,
                "/test"
            ));

        clearInvocations(entities, locks, dispatches);
    }

    private View publish() {
        return service.publishDisplay(
            ad.id, ad.revision, actor, creatives, users
        );
    }

    private void rejected() {
        Status before = ad.status;
        long revision = ad.revision;

        assertThrows(AuthException.class, this::publish);

        assertEquals(before, ad.status);
        assertEquals(revision, ad.revision);

        verify(entities, never()).persist(
            any(AdvertisementHistory.class)
        );
    }

    @Test
    void packageBlocksExistingImagePublication() {
        when(packages.existsById_AdvertisementId(ad.id))
            .thenReturn(true);

        rejected();

        verify(packages)
            .existsById_AdvertisementId(ad.id);
    }

    @Test
    void packageBlocksExistingVideoPublication() {
        creative.format = AdvertisementCreative.Format.VIDEO;

        when(assets.metadata(ad.id, mediaId))
            .thenReturn(new Media(
                mediaId, "test.mp4",
                "video/mp4", 2048, "/test"
            ));

        when(packages.existsById_AdvertisementId(ad.id))
            .thenReturn(true);

        rejected();
    }

    @Test
    void packageBlocksExistingHtmlPublication() {
        creative.format = AdvertisementCreative.Format.HTML;
        creative.mediaId = null;
        creative.htmlContent = "<div>Banner</div>";

        when(packages.existsById_AdvertisementId(ad.id))
            .thenReturn(true);

        rejected();
    }

    @Test
    void packageBlocksPausedAdvertisementRepublication() {
        ad.status = Status.PAUSED;

        when(packages.existsById_AdvertisementId(ad.id))
            .thenReturn(true);

        rejected();
    }

    @Test
    void packageBlocksLocalizedAdvertisementPublication() {
        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        when(creatives.findByAdvertisementIdAndLocale(
            ad.id, AdvertisementCreative.LocaleSlot.UZ
        )).thenReturn(Optional.of(creative));

        when(creatives.findByAdvertisementIdAndLocale(
            ad.id, AdvertisementCreative.LocaleSlot.RU
        )).thenReturn(Optional.of(creative));

        when(packages.existsById_AdvertisementId(ad.id))
            .thenReturn(true);

        rejected();
    }

    @Test
    void packageCheckRunsAfterAdvertisementLock() {
        when(packages.existsById_AdvertisementId(ad.id))
            .thenReturn(true);

        rejected();

        var order = inOrder(locks, packages);

        order.verify(locks)
            .lock("advertisement:" + ad.id);

        order.verify(packages)
            .existsById_AdvertisementId(ad.id);

        verifyNoInteractions(creatives);
    }

    @Test
    void validImageAdvertisementPublished() {
        long revision = ad.revision;

        var result = publish();

        assertEquals(
            Status.PUBLISHED,
            result.advertisement().status()
        );

        assertEquals(
            revision + 1,
            result.advertisement().revision()
        );

        verify(locks).lock("advertisement:" + ad.id);

        verify(entities).persist(
            any(AdvertisementHistory.class)
        );

        verify(entities, never()).persist(
            any(AdvertisementDispatch.class)
        );
    }

    @Test
    void validVideoAdvertisementPublished() {
        creative.format = AdvertisementCreative.Format.VIDEO;

        when(assets.metadata(ad.id, mediaId))
            .thenReturn(new Media(
                mediaId, "test.mp4",
                "video/mp4", 2048, "/test"
            ));

        assertEquals(
            Status.PUBLISHED,
            publish().advertisement().status()
        );
    }

    @Test
    void disabledAudienceRejected() {
        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.DISABLED;

        rejected();
    }

    @Test
    void publicAudienceRejected() {
        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.ALL_USERS;

        rejected();
    }

    @Test
    void missingAccountRejected() {
        display.testUserId = null;
        rejected();
    }

    @Test
    void blockedAccountRejected() {
        user.setStatus("BLOCKED");
        rejected();
    }

    @Test
    void reviewerAccountRejected() {
        user.setReviewerTestAccount(true);
        rejected();
    }

    @Test
    void noPlatformRejected() {
        ad.webEnabled = false;
        ad.appEnabled = false;
        rejected();
    }

    @Test
    void noPlacementRejected() {
        display.homeBanner = false;
        rejected();
    }

    @Test
    void missingCreativeRejected() {
        when(creatives.findByAdvertisementIdAndLocale(
            ad.id,
            AdvertisementCreative.LocaleSlot.UNIVERSAL
        )).thenReturn(Optional.empty());

        rejected();
    }

    @Test
    void htmlCreativeRejected() {
        creative.format = AdvertisementCreative.Format.HTML;
        creative.mediaId = null;
        rejected();
    }

    @Test
    void wrongMediaTypeRejected() {
        when(assets.metadata(ad.id, mediaId))
            .thenReturn(new Media(
                mediaId, "test.mp4",
                "video/mp4", 1024, "/test"
            ));

        rejected();
    }

    @Test
    void oversizedImageRejected() {
        when(assets.metadata(ad.id, mediaId))
            .thenReturn(new Media(
                mediaId, "test.png",
                "image/png", 2097153, "/test"
            ));

        rejected();
    }

    @Test
    void expiredAdvertisementRejected() {
        ad.endsAt = Instant.now().minusSeconds(60);
        rejected();
    }

    @Test
    void dispatchedAdvertisementRejected() {
        when(dispatches.existsByAdvertisementId(ad.id))
            .thenReturn(true);

        rejected();
    }

    @Test
    void alreadyPublishedRejected() {
        ad.status = Status.PUBLISHED;
        rejected();
    }

    @Test
    void staleRevisionRejected() {
        assertThrows(AuthException.class, () ->
            service.publishDisplay(
                ad.id,
                ad.revision + 1,
                actor,
                creatives,
                users
            )
        );

        assertEquals(Status.DRAFT, ad.status);
    }

    @Test
    void missingLocalizedCreativeRejected() {
        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        when(creatives.findByAdvertisementIdAndLocale(
            ad.id,
            AdvertisementCreative.LocaleSlot.UZ
        )).thenReturn(Optional.of(creative));

        rejected();
    }

    @Test
    void bothLocalizedCreativesAccepted() {
        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        when(creatives.findByAdvertisementIdAndLocale(
            ad.id,
            AdvertisementCreative.LocaleSlot.UZ
        )).thenReturn(Optional.of(creative));

        when(creatives.findByAdvertisementIdAndLocale(
            ad.id,
            AdvertisementCreative.LocaleSlot.RU
        )).thenReturn(Optional.of(creative));

        assertEquals(
            Status.PUBLISHED,
            publish().advertisement().status()
        );
    }

    @Test
    void validHtmlAdvertisementPublished() {
        creative.format = AdvertisementCreative.Format.HTML;
        creative.mediaId = null;
        creative.htmlContent = "<div>Oson Market</div>";

        assertEquals(
            Status.PUBLISHED,
            publish().advertisement().status()
        );

        verify(entities, never()).persist(
            any(AdvertisementDispatch.class)
        );
    }

    @Test
    void unsafeHtmlPublicationRejected() {
        creative.format = AdvertisementCreative.Format.HTML;
        creative.mediaId = null;
        creative.htmlContent = "<script>alert(1)</script>";

        rejected();
    }

    @Test
    void htmlWithExternalCssRejected() {
        creative.format = AdvertisementCreative.Format.HTML;
        creative.mediaId = null;
        creative.htmlContent =
            "<style>div{background:"
            + "url(https://example.com/a.png)}</style>"
            + "<div>Banner</div>";

        rejected();
    }

    @Test
    void htmlWithMediaReferenceRejected() {
        creative.format = AdvertisementCreative.Format.HTML;
        creative.htmlContent = "<div>Banner</div>";

        rejected();
    }

    @Test
    void publicHtmlPublicationRejected() {
        creative.format = AdvertisementCreative.Format.HTML;
        creative.mediaId = null;
        creative.htmlContent = "<div>Banner</div>";

        display.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.ALL_USERS;

        rejected();
    }

    @Test
    void pausedHtmlAdvertisementCanBePublished() {
        ad.status = Status.PAUSED;

        creative.format = AdvertisementCreative.Format.HTML;
        creative.mediaId = null;
        creative.htmlContent = "<div>Banner</div>";

        assertEquals(
            Status.PUBLISHED,
            publish().advertisement().status()
        );
    }

    @Test
    void publicationDoesNotModifyStoredHtml() {
        String content = "<div>Original banner</div>";

        creative.format = AdvertisementCreative.Format.HTML;
        creative.mediaId = null;
        creative.htmlContent = content;

        publish();

        assertEquals(content, creative.htmlContent);
    }

    @Test
    void bothLocalizedHtmlCreativesAccepted() {
        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        creative.format = AdvertisementCreative.Format.HTML;
        creative.mediaId = null;
        creative.htmlContent = "<div lang='uz'>Chegirma</div>";

        var russian = new AdvertisementCreative();

        russian.format = AdvertisementCreative.Format.HTML;
        russian.htmlContent = "<div lang='ru'>Скидка</div>";

        when(creatives.findByAdvertisementIdAndLocale(
            ad.id,
            AdvertisementCreative.LocaleSlot.UZ
        )).thenReturn(Optional.of(creative));

        when(creatives.findByAdvertisementIdAndLocale(
            ad.id,
            AdvertisementCreative.LocaleSlot.RU
        )).thenReturn(Optional.of(russian));

        assertEquals(
            Status.PUBLISHED,
            publish().advertisement().status()
        );
    }

    @Test
    void unsafeRussianCreativeBlocksPublication() {
        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        creative.format = AdvertisementCreative.Format.HTML;
        creative.mediaId = null;
        creative.htmlContent = "<div>Chegirma</div>";

        var russian = new AdvertisementCreative();

        russian.format = AdvertisementCreative.Format.HTML;
        russian.htmlContent = "<script>alert(1)</script>";

        when(creatives.findByAdvertisementIdAndLocale(
            ad.id,
            AdvertisementCreative.LocaleSlot.UZ
        )).thenReturn(Optional.of(creative));

        when(creatives.findByAdvertisementIdAndLocale(
            ad.id,
            AdvertisementCreative.LocaleSlot.RU
        )).thenReturn(Optional.of(russian));

        rejected();
    }

    @Test
    void mixedImageAndHtmlCreativesAccepted() {
        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        var russian = new AdvertisementCreative();

        russian.format = AdvertisementCreative.Format.HTML;
        russian.htmlContent = "<div lang='ru'>Скидка</div>";

        when(creatives.findByAdvertisementIdAndLocale(
            ad.id,
            AdvertisementCreative.LocaleSlot.UZ
        )).thenReturn(Optional.of(creative));

        when(creatives.findByAdvertisementIdAndLocale(
            ad.id,
            AdvertisementCreative.LocaleSlot.RU
        )).thenReturn(Optional.of(russian));

        assertEquals(
            Status.PUBLISHED,
            publish().advertisement().status()
        );
    }
}
