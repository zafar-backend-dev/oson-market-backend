package uz.osonmarket.advertising.admin;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.auth.persistence.AuthLocks;
import uz.osonmarket.auth.persistence.UserRepository;
import uz.osonmarket.domain.identity.User;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class AdvertisementAudienceActivationTest {

    private final UUID id = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();

    private AdvertisementRepository advertisements;
    private AdvertisementDisplaySettingsRepository settings;
    private UserRepository users;
    private AuthLocks locks;
    private AdvertisementDispatchRepository dispatches;

    private AdvertisementAudienceService service;
    private Advertisement ad;
    private AdvertisementDisplaySettings display;
    private User user;

    @BeforeEach
    void setup() {
        advertisements = mock(AdvertisementRepository.class);
        settings = mock(AdvertisementDisplaySettingsRepository.class);
        users = mock(UserRepository.class);
        locks = mock(AuthLocks.class);
        dispatches = mock(AdvertisementDispatchRepository.class);

        service = new AdvertisementAudienceService(
            advertisements, settings, users, locks, dispatches
        );

        ad = new Advertisement();
        ad.id = id;
        ad.status = AdvertisementModel.Status.DRAFT;

        display = new AdvertisementDisplaySettings();
        display.advertisementId = id;

        user = new User();
        user.setId(target);
        user.setEmail("test@example.com");
        user.setRole("USER");
        user.setStatus("ACTIVE");
        user.setEmailVerifiedAt(Instant.now());

        when(advertisements.findById(id))
            .thenReturn(Optional.of(ad));

        when(settings.findById(id))
            .thenReturn(Optional.of(display));

        when(settings.save(any(AdvertisementDisplaySettings.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        when(users.findByEmail("test@example.com"))
            .thenReturn(Optional.of(user));

        when(users.findById(target))
            .thenReturn(Optional.of(user));
    }

    private AdvertisementAudienceDto.View activate() {
        return service.update(
            id,
            new AdvertisementAudienceDto.Input(
                AdvertisementAudienceDto.Mode.TEST_ONLY,
                "test@example.com",
                false
            ),
            actor
        );
    }

    private void rejected() {
        assertThrows(AuthException.class, this::activate);
        verify(settings, never()).save(any());
    }

    @Test
    void verifiedUserAccepted() {
        var result = activate();

        assertEquals(
            AdvertisementAudienceDto.Mode.TEST_ONLY,
            result.mode()
        );

        assertEquals(target, result.testUserId());
        assertEquals(actor, result.updatedBy());

        verify(locks).lock("advertisement:" + id);
    }

    @Test
    void selectedAccountOnly() {
        activate();

        assertTrue(display.isVisibleTo(target));
        assertFalse(display.isVisibleTo(UUID.randomUUID()));
        assertFalse(display.isVisibleTo(null));
    }

    @Test
    void adminAccountRejected() {
        user.setRole("ADMIN");
        rejected();
    }

    @Test
    void inactiveAccountRejected() {
        user.setStatus("BLOCKED");
        rejected();
    }

    @Test
    void unverifiedAccountRejected() {
        user.setEmailVerifiedAt(null);
        rejected();
    }

    @Test
    void reviewerAccountRejected() {
        user.setReviewerTestAccount(true);
        rejected();
    }

    @Test
    void unknownAccountRejected() {
        when(users.findByEmail("test@example.com"))
            .thenReturn(Optional.empty());

        rejected();
    }

    @Test
    void missingSettingsRejected() {
        when(settings.findById(id))
            .thenReturn(Optional.empty());

        rejected();
    }

    @Test
    void publishedAudienceChangeRejected() {
        ad.status = AdvertisementModel.Status.PUBLISHED;
        rejected();
    }

    @Test
    void archivedAdvertisementRejected() {
        ad.status = AdvertisementModel.Status.ARCHIVED;
        rejected();
    }

    @Test
    void pausedAdvertisementAccepted() {
        ad.status = AdvertisementModel.Status.PAUSED;

        assertEquals(target, activate().testUserId());
    }

    @Test
    void dispatchedAdvertisementRejected() {
        when(dispatches.existsByAdvertisementId(id))
            .thenReturn(true);

        rejected();
    }

    @Test
    void publicAudienceRemainsBlocked() {
        assertThrows(AuthException.class, () ->
            service.update(
                id,
                new AdvertisementAudienceDto.Input(
                    AdvertisementAudienceDto.Mode.ALL_USERS,
                    null,
                    true
                ),
                actor
            )
        );

        verify(settings, never()).save(any());
    }

    @Test
    void disablingRevokesSelectedAccount() {
        activate();

        var result = service.update(
            id,
            new AdvertisementAudienceDto.Input(
                AdvertisementAudienceDto.Mode.DISABLED,
                null,
                false
            ),
            actor
        );

        assertNull(result.testUserId());
        assertFalse(display.isVisibleTo(target));
    }

    @Test
    void emailNormalizationWorks() {
        var result = service.resolveAccount(
            " TEST@EXAMPLE.COM "
        );

        assertEquals(target, result.id());
    }

    @Test
    void emptyEmailRejected() {
        assertThrows(AuthException.class, () ->
            service.update(
                id,
                new AdvertisementAudienceDto.Input(
                    AdvertisementAudienceDto.Mode.TEST_ONLY,
                    "",
                    false
                ),
                actor
            )
        );

        verify(settings, never()).save(any());
    }
}