package uz.osonmarket.advertising.admin;

import java.util.UUID;
import jakarta.persistence.EntityManager;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.auth.persistence.AuthLocks;
import uz.osonmarket.catalog.persistence.ProductRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdvertisementPushSendGuardTest {

    private final UUID id = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();

    private EntityManager entities;
    private AdvertisementRepository advertisements;
    private AdvertisementHistoryRepository history;
    private AdvertisementAssets assets;
    private AuthLocks locks;
    private ObjectMapper json;
    private AdvertisementDispatchRepository dispatches;
    private ProductRepository products;
    private AdvertisementDisplaySettingsRepository settings;
    private AdvertisementService service;

    @BeforeEach
    void setup() {
        entities = mock(EntityManager.class);
        advertisements = mock(AdvertisementRepository.class);
        history = mock(AdvertisementHistoryRepository.class);
        assets = mock(AdvertisementAssets.class);
        locks = mock(AuthLocks.class);
        json = mock(ObjectMapper.class);
        dispatches = mock(AdvertisementDispatchRepository.class);
        products = mock(ProductRepository.class);
        settings = mock(
            AdvertisementDisplaySettingsRepository.class
        );

        service = new AdvertisementService(
            entities,
            advertisements,
            history,
            assets,
            locks,
            json,
            dispatches,
            products,
            settings,
            org.mockito.Mockito.mock(uz.osonmarket.catalog.persistence.CategoryRepository.class)
        , org.mockito.Mockito.mock(AdvertisementPackageRepository.class));
    }

    @Test
    void displayAdvertisementCannotSendPush() {
        when(settings.existsById(id)).thenReturn(true);

        assertThrows(AuthException.class, () ->
            service.send(id, 1L, actor)
        );

        verifyNoInteractions(entities, dispatches);
    }

    @Test
    void guardRunsAfterAdvertisementLock() {
        when(settings.existsById(id)).thenReturn(true);

        assertThrows(AuthException.class, () ->
            service.send(id, 1L, actor)
        );

        var order = inOrder(locks, settings);

        order.verify(locks)
            .lock("advertisement:" + id);

        order.verify(settings)
            .existsById(id);
    }

    @Test
    void blockedPushDoesNotModifyAdvertisement() {
        when(settings.existsById(id)).thenReturn(true);

        assertThrows(AuthException.class, () ->
            service.send(id, 2L, actor)
        );

        verifyNoInteractions(
            advertisements,
            history,
            assets,
            products,
            json,
            entities
        );
    }

    @Test
    void legacyAdvertisementPassesDisplayGuard() {
        when(settings.existsById(id)).thenReturn(false);

        assertThrows(AuthException.class, () ->
            service.send(id, 1L, actor)
        );

        verify(dispatches)
            .findByAdvertisementIdAndRequestedRevision(
                id, 1L
            );

        verify(advertisements).findById(id);
        verifyNoInteractions(entities);
    }
}