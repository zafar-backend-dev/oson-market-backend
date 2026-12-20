package uz.osonmarket.advertising.admin;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.auth.persistence.AuthLocks;
import uz.osonmarket.auth.persistence.UserRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdvertisementPushSeparationTest {

    private final UUID id = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();

    private AdvertisementRepository advertisements;
    private AdvertisementDisplaySettingsRepository settings;
    private AdvertisementDispatchRepository dispatches;
    private AuthLocks locks;
    private UserRepository users;

    private AdvertisementDisplayService displayService;
    private AdvertisementAudienceService audienceService;

    @BeforeEach
    void setup() {
        advertisements = mock(AdvertisementRepository.class);
        settings = mock(AdvertisementDisplaySettingsRepository.class);
        dispatches = mock(AdvertisementDispatchRepository.class);
        locks = mock(AuthLocks.class);
        users = mock(UserRepository.class);

        displayService = new AdvertisementDisplayService(
            advertisements, settings, locks, dispatches
        );

        audienceService = new AdvertisementAudienceService(
            advertisements, settings, users, locks, dispatches
        );

        var ad = new Advertisement();
        ad.id = id;
        ad.status = AdvertisementModel.Status.DRAFT;

        when(advertisements.findById(id))
            .thenReturn(Optional.of(ad));

        when(settings.save(any(AdvertisementDisplaySettings.class)))
            .thenAnswer(call -> call.getArgument(0));
    }

    private AdvertisementDisplayDto.Input displayInput() {
        return new AdvertisementDisplayDto.Input(
            true, true, false, false, true, false,
            5, AdvertisementDisplayDto.ContentMode.UNIVERSAL
        );
    }

    private AdvertisementAudienceDto.Input audienceInput() {
        return new AdvertisementAudienceDto.Input(
            AdvertisementAudienceDto.Mode.DISABLED,
            null, false
        );
    }

    @Test
    void dispatchedAdCannotBecomeDisplayAd() {
        when(dispatches.existsByAdvertisementId(id))
            .thenReturn(true);

        assertThrows(AuthException.class, () ->
            displayService.update(id, displayInput())
        );

        verify(settings, never()).save(any());
    }

    @Test
    void dispatchedAdCannotChangeAudience() {
        when(dispatches.existsByAdvertisementId(id))
            .thenReturn(true);

        assertThrows(AuthException.class, () ->
            audienceService.update(id, audienceInput(), actor)
        );

        verify(settings, never()).save(any());
    }

    @Test
    void undispatchedAdAcceptsDisplaySettings() {
        var result = displayService.update(id, displayInput());

        assertTrue(result.homeBanner());
        assertTrue(result.homePopup());
        assertEquals(5, result.closeDelaySeconds());

        verify(settings).save(any());
    }

    @Test
    void undispatchedAdAcceptsDisabledAudience() {
        var result = audienceService.update(
            id, audienceInput(), actor
        );

        assertEquals(
            AdvertisementAudienceDto.Mode.DISABLED,
            result.mode()
        );

        assertNull(result.testUserId());
    }

    @Test
    void displayGuardRunsUnderAdvertisementLock() {
        when(dispatches.existsByAdvertisementId(id))
            .thenReturn(true);

        assertThrows(AuthException.class, () ->
            displayService.update(id, displayInput())
        );

        var order = inOrder(locks, dispatches);

        order.verify(locks).lock("advertisement:" + id);
        order.verify(dispatches).existsByAdvertisementId(id);
    }

    @Test
    void audienceGuardRunsUnderAdvertisementLock() {
        when(dispatches.existsByAdvertisementId(id))
            .thenReturn(true);

        assertThrows(AuthException.class, () ->
            audienceService.update(id, audienceInput(), actor)
        );

        var order = inOrder(locks, dispatches);

        order.verify(locks).lock("advertisement:" + id);
        order.verify(dispatches).existsByAdvertisementId(id);
    }
}