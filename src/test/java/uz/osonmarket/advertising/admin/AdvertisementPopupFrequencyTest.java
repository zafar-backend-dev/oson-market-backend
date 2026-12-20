package uz.osonmarket.advertising.admin;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;

import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.auth.persistence.AuthLocks;

class AdvertisementPopupFrequencyTest {

    private AdvertisementDisplayDto.Input input(
            AdvertisementDisplayDto.PopupFrequency mode,
            Integer minutes) {

        return new AdvertisementDisplayDto.Input(
            true, true, true, true, true, true,
            6,
            AdvertisementDisplayDto.ContentMode.UNIVERSAL,
            mode,
            minutes
        );
    }

    private boolean valid(AdvertisementDisplayDto.Input input) {
        try (var factory =
                Validation.buildDefaultValidatorFactory()) {
            return factory.getValidator()
                .validate(input).isEmpty();
        }
    }

    @Test
    void entityDefaultsToSession() {
        var settings = new AdvertisementDisplaySettings();

        assertEquals(
            AdvertisementDisplaySettings.PopupFrequency.SESSION,
            settings.popupFrequency
        );
    }

    @Test
    void entityDefaultIntervalIsSixty() {
        assertEquals(
            60,
            new AdvertisementDisplaySettings().popupIntervalMinutes
        );
    }

    @Test
    void allFourModesAreValid() {
        for (var mode :
                AdvertisementDisplayDto.PopupFrequency.values()) {
            assertTrue(valid(input(mode, 30)));
        }

        assertEquals(
            4,
            AdvertisementDisplayDto.PopupFrequency.values().length
        );
    }

    @Test
    void minimumIntervalAccepted() {
        assertTrue(valid(input(
            AdvertisementDisplayDto.PopupFrequency.INTERVAL, 1
        )));
    }

    @Test
    void maximumIntervalAccepted() {
        assertTrue(valid(input(
            AdvertisementDisplayDto.PopupFrequency.INTERVAL, 1440
        )));
    }

    @Test
    void zeroIntervalRejected() {
        assertFalse(valid(input(
            AdvertisementDisplayDto.PopupFrequency.INTERVAL, 0
        )));
    }

    @Test
    void excessiveIntervalRejected() {
        assertFalse(valid(input(
            AdvertisementDisplayDto.PopupFrequency.INTERVAL, 1441
        )));
    }

    @Test
    void negativeIntervalRejected() {
        assertFalse(valid(input(
            AdvertisementDisplayDto.PopupFrequency.INTERVAL, -1
        )));
    }

    @Test
    void oldInputConstructorRemainsCompatible() {
        var old = new AdvertisementDisplayDto.Input(
            true, false, false, false, true, false,
            5,
            AdvertisementDisplayDto.ContentMode.UNIVERSAL
        );

        assertNull(old.popupFrequency());
        assertNull(old.popupIntervalMinutes());
        assertTrue(valid(old));
    }

    @Test
    void serviceSavesFrequencyAndPreservesItForOldClients() {
        var advertisements = mock(AdvertisementRepository.class);
        var settings = mock(
            AdvertisementDisplaySettingsRepository.class
        );
        var locks = mock(AuthLocks.class);
        var dispatches = mock(
            AdvertisementDispatchRepository.class
        );

        UUID id = UUID.randomUUID();

        var ad = new Advertisement();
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

        var service = new AdvertisementDisplayService(
            advertisements,
            settings,
            locks,
            dispatches
        );

        var saved = service.update(
            id,
            input(
                AdvertisementDisplayDto.PopupFrequency.INTERVAL,
                30
            )
        );

        assertEquals(
            AdvertisementDisplayDto.PopupFrequency.INTERVAL,
            saved.popupFrequency()
        );

        assertEquals(30, saved.popupIntervalMinutes());

        var preserved = service.update(id, input(null, null));

        assertEquals(
            AdvertisementDisplayDto.PopupFrequency.INTERVAL,
            preserved.popupFrequency()
        );

        assertEquals(30, preserved.popupIntervalMinutes());

        assertThrows(
            AuthException.class,
            () -> service.update(
                id,
                input(
                    AdvertisementDisplayDto.PopupFrequency.INTERVAL,
                    1441
                )
            )
        );
    }
}