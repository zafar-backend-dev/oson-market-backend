package uz.osonmarket.advertising.admin;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.auth.persistence.AuthLocks;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdvertisementDisplayProtectionTest {

    private final UUID id = UUID.randomUUID();

    private AdvertisementRepository advertisements;
    private AdvertisementDisplaySettingsRepository settings;
    private AdvertisementDispatchRepository dispatches;
    private AuthLocks locks;
    private AdvertisementDisplayService service;
    private Advertisement ad;

    @BeforeEach
    void setup() {
        advertisements = mock(AdvertisementRepository.class);
        settings = mock(
            AdvertisementDisplaySettingsRepository.class
        );
        dispatches = mock(
            AdvertisementDispatchRepository.class
        );
        locks = mock(AuthLocks.class);

        service = new AdvertisementDisplayService(
            advertisements, settings, locks, dispatches
        );

        ad = new Advertisement();
        ad.id = id;
        ad.status = AdvertisementModel.Status.DRAFT;

        var item = new AdvertisementDisplaySettings();
        item.advertisementId = id;

        when(advertisements.findById(id))
            .thenReturn(Optional.of(ad));

        when(settings.findById(id))
            .thenReturn(Optional.of(item));

        when(settings.save(any(AdvertisementDisplaySettings.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private AdvertisementDisplayDto.Input input() {
        return new AdvertisementDisplayDto.Input(
            true, true, true, true, true, true,
            5,
            AdvertisementDisplayDto.ContentMode.UNIVERSAL,
            AdvertisementDisplayDto.PopupFrequency.INTERVAL,
            30
        );
    }

    @Test
    void publishedSettingsCannotBeChanged() {
        ad.status = AdvertisementModel.Status.PUBLISHED;

        assertThrows(AuthException.class,
            () -> service.update(id, input()));

        verify(settings, never()).save(any());
    }

    @Test
    void archivedSettingsCannotBeChanged() {
        ad.status = AdvertisementModel.Status.ARCHIVED;

        assertThrows(AuthException.class,
            () -> service.update(id, input()));

        verify(settings, never()).save(any());
    }

    @Test
    void draftSettingsCanBeChanged() {
        var result = service.update(id, input());

        assertTrue(result.homeBanner());
        assertTrue(result.homePopup());
        assertEquals(30, result.popupIntervalMinutes());
    }

    @Test
    void pausedSettingsCanBeChanged() {
        ad.status = AdvertisementModel.Status.PAUSED;

        var result = service.update(id, input());

        assertTrue(result.homePopup());
        assertEquals(5, result.closeDelaySeconds());
    }

    @Test
    void publishedSettingsRemainReadable() {
        ad.status = AdvertisementModel.Status.PUBLISHED;

        assertNotNull(service.get(id));
        verify(settings, never()).save(any());
    }

    @Test
    void dispatchedAdvertisementRemainsProtected() {
        when(dispatches.existsByAdvertisementId(id))
            .thenReturn(true);

        assertThrows(AuthException.class,
            () -> service.update(id, input()));

        verify(settings, never()).save(any());
    }

    @Test
    void updateUsesAdvertisementLock() {
        service.update(id, input());

        verify(locks).lock("advertisement:" + id);
    }
}