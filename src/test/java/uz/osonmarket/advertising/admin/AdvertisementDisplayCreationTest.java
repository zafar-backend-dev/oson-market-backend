package uz.osonmarket.advertising.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import uz.osonmarket.advertising.admin.AdvertisementModel.*;
import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.auth.persistence.AuthLocks;
import uz.osonmarket.catalog.persistence.ProductRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdvertisementDisplayCreationTest {

    private EntityManager entities;
    private AdvertisementAssets assets;
    private AdvertisementDispatchRepository dispatches;
    private AdvertisementDisplaySettingsRepository settings;
    private AdvertisementService service;
    private uz.osonmarket.catalog.persistence.CategoryRepository categories;

    private final UUID actor = UUID.randomUUID();

    @BeforeEach
    void setup() {
        entities = mock(EntityManager.class);
        assets = mock(AdvertisementAssets.class);
        dispatches = mock(AdvertisementDispatchRepository.class);
        settings = mock(AdvertisementDisplaySettingsRepository.class);
        categories = mock(uz.osonmarket.catalog.persistence.CategoryRepository.class);

        service = new AdvertisementService(
            entities,
            mock(AdvertisementRepository.class),
            mock(AdvertisementHistoryRepository.class),
            assets,
            mock(AuthLocks.class),
            new ObjectMapper().findAndRegisterModules(),
            dispatches,
            mock(ProductRepository.class),
            settings,
            categories
        , org.mockito.Mockito.mock(AdvertisementPackageRepository.class));
    }

    private Input input(Set<Channel> channels) {
        return new Input(
            new Translation("Test reklama", "Test"),
            new Translation("Test advertisement", "Test"),
            channels,
            null,
            null,
            null,
            0
        );
    }

    private AdvertisementDisplaySettings capturedSettings() {
        var captor = ArgumentCaptor.forClass(
            AdvertisementDisplaySettings.class
        );

        verify(entities).persist(captor.capture());

        return captor.getValue();
    }

    @Test
    void createsDraft() {
        var result = service.createDisplay(
            input(Set.of(Channel.WEB, Channel.APP)), actor
        );

        assertEquals(
            Status.DRAFT,
            result.advertisement().status()
        );

        assertEquals(
            Visibility.DRAFT,
            result.visibility()
        );
    }

    @Test
    void websiteOnly() {
        var result = service.createDisplay(
            input(Set.of(Channel.WEB)), actor
        );

        assertEquals(
            Set.of(Channel.WEB),
            result.advertisement().channels()
        );
    }

    @Test
    void androidOnly() {
        var result = service.createDisplay(
            input(Set.of(Channel.APP)), actor
        );

        assertEquals(
            Set.of(Channel.APP),
            result.advertisement().channels()
        );
    }

    @Test
    void bothPlatforms() {
        var result = service.createDisplay(
            input(Set.of(Channel.WEB, Channel.APP)), actor
        );

        assertEquals(
            Set.of(Channel.WEB, Channel.APP),
            result.advertisement().channels()
        );
    }

    @Test
    void audienceDisabledByDefault() {
        service.createDisplay(
            input(Set.of(Channel.WEB)), actor
        );

        var item = capturedSettings();

        assertEquals(
            AdvertisementDisplaySettings.AudienceMode.DISABLED,
            item.audienceMode
        );

        assertNull(item.testUserId);
        assertFalse(item.isVisibleTo(actor));
        assertFalse(item.isVisibleTo(null));
    }

    @Test
    void placementsDisabledByDefault() {
        service.createDisplay(
            input(Set.of(Channel.APP)), actor
        );

        var item = capturedSettings();

        assertFalse(item.homeBanner);
        assertFalse(item.betweenCategories);
        assertFalse(item.betweenProducts);
        assertFalse(item.productDetail);
        assertFalse(item.homePopup);
        assertFalse(item.searchResults);
    }

    @Test
    void defaultCloseDelayIsZero() {
        service.createDisplay(
            input(Set.of(Channel.WEB)), actor
        );

        assertEquals(
            0,
            capturedSettings().closeDelaySeconds
        );
    }

    @Test
    void universalContentByDefault() {
        service.createDisplay(
            input(Set.of(Channel.WEB)), actor
        );

        assertEquals(
            AdvertisementDisplaySettings.ContentMode.UNIVERSAL,
            capturedSettings().contentMode
        );
    }

    @Test
    void settingsBelongToCreatedAdvertisement() {
        var result = service.createDisplay(
            input(Set.of(Channel.WEB)), actor
        );

        var item = capturedSettings();

        assertEquals(
            result.advertisement().id(),
            item.advertisementId
        );

        assertEquals(actor, item.audienceUpdatedBy);
    }

    @Test
    void targetIsOptional() {
        var result = service.createDisplay(
            input(Set.of(Channel.WEB)), actor
        );

        assertNull(result.advertisement().targetUrl());
    }

    @Test
    void emptyChannelsRejected() {
        assertThrows(
            AuthException.class,
            () -> service.createDisplay(
                input(Set.of()), actor
            )
        );

        verifyNoInteractions(entities);
    }

    @Test
    void invalidScheduleRejected() {
        Instant now = Instant.now();

        var invalid = new Input(
            new Translation("Test UZ", null),
            new Translation("Test RU", null),
            Set.of(Channel.WEB),
            null,
            now,
            now.minusSeconds(60),
            0
        );

        assertThrows(
            AuthException.class,
            () -> service.createDisplay(invalid, actor)
        );

        verifyNoInteractions(entities);
    }

    @Test
    void externalHttpsTargetAccepted() {
        var result = service.createDisplay(
            targetInput("https://example.com/campaign"), actor
        );

        assertEquals(
            "https://example.com/campaign",
            result.advertisement().targetUrl()
        );
    }

    @Test
    void unsafeHttpTargetRejected() {
        assertThrows(
            AuthException.class,
            () -> service.createDisplay(
                targetInput("http://example.com"), actor
            )
        );

        verifyNoInteractions(entities);
    }

    @Test
    void javascriptTargetRejected() {
        assertThrows(
            AuthException.class,
            () -> service.createDisplay(
                targetInput("javascript:alert(1)"), actor
            )
        );

        verifyNoInteractions(entities);
    }

    @Test
    void adminTargetRejected() {
        assertThrows(
            AuthException.class,
            () -> service.createDisplay(
                targetInput("/admin/advertisements"), actor
            )
        );

        verifyNoInteractions(entities);
    }

    @Test
    void existingCategoryAccepted() {
        UUID id = UUID.randomUUID();

        when(categories.existsById(id))
            .thenReturn(true);

        String path = "/catalog?category=" + id;

        var result = service.createDisplay(
            targetInput(path), actor
        );

        assertEquals(
            path,
            result.advertisement().targetUrl()
        );
    }

    @Test
    void missingCategoryRejected() {
        UUID id = UUID.randomUUID();

        assertThrows(
            AuthException.class,
            () -> service.createDisplay(
                targetInput("/catalog?category=" + id),
                actor
            )
        );

        verifyNoInteractions(entities);
    }

    @Test
    void ownWebsiteNormalized() {
        var result = service.createDisplay(
            targetInput("https://osonmarket24.uz/catalog"),
            actor
        );

        assertEquals(
            "/catalog",
            result.advertisement().targetUrl()
        );
    }

    private Input targetInput(String target) {
        return new Input(
            new Translation("Test UZ", null),
            new Translation("Test RU", null),
            Set.of(Channel.WEB),
            target,
            null,
            null,
            0
        );
    }

    @Test
    void creationDoesNotDispatchPush() {
        service.createDisplay(
            input(Set.of(Channel.WEB, Channel.APP)), actor
        );

        verifyNoInteractions(dispatches);

        verify(entities, never()).persist(
            any(AdvertisementDispatch.class)
        );
    }

    @Test
    void initialRevisionAndActorRecorded() {
        var result = service.createDisplay(
            input(Set.of(Channel.WEB)), actor
        );

        assertEquals(
            1L,
            result.advertisement().revision()
        );

        assertEquals(
            actor,
            result.advertisement().createdBy()
        );

        assertEquals(
            actor,
            result.advertisement().updatedBy()
        );

        var captor = ArgumentCaptor.forClass(
            AdvertisementHistory.class
        );

        verify(entities).persist(captor.capture());

        assertEquals("CREATED", captor.getValue().action);
        assertEquals(1L, captor.getValue().revision);
    }

    @Test
    void parentFlushedBeforeSettings() {
        service.createDisplay(
            input(Set.of(Channel.WEB)), actor
        );

        var order = inOrder(entities);

        order.verify(entities).persist(
            any(Advertisement.class)
        );

        order.verify(entities).persist(
            any(AdvertisementHistory.class)
        );

        order.verify(entities).flush();

        order.verify(entities).persist(
            any(AdvertisementDisplaySettings.class)
        );
    }
}