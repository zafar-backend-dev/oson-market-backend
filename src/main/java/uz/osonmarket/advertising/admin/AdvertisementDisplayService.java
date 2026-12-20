package uz.osonmarket.advertising.admin;

import java.time.Instant;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.auth.persistence.AuthLocks;

@Service
class AdvertisementDisplayService {

    private final AdvertisementRepository advertisements;
    private final AdvertisementDisplaySettingsRepository settings;
    private final AuthLocks locks;
    private final AdvertisementDispatchRepository dispatches;

    AdvertisementDisplayService(
        AdvertisementRepository advertisements,
        AdvertisementDisplaySettingsRepository settings,
        AuthLocks locks,
        AdvertisementDispatchRepository dispatches
    ) {
        this.advertisements = advertisements;
        this.settings = settings;
        this.locks = locks;
        this.dispatches = dispatches;
    }

    @Transactional(readOnly = true)
    public AdvertisementDisplayDto.View get(UUID id) {
        requireAdvertisement(id);

        return settings.findById(id)
            .map(this::view)
            .orElseGet(() -> view(new AdvertisementDisplaySettings()));
    }

    @Transactional
    public AdvertisementDisplayDto.View update(
        UUID id,
        AdvertisementDisplayDto.Input input
    ) {
        locks.lock("advertisement:" + id);

        if (dispatches.existsByAdvertisementId(id)) {
            throw new AuthException(
                HttpStatus.CONFLICT,
                "advertisement.invalidStatus"
            );
        }

        Advertisement ad = requireAdvertisement(id);

        if (ad.status != AdvertisementModel.Status.DRAFT
            && ad.status != AdvertisementModel.Status.PAUSED) {
            throw new AuthException(
                HttpStatus.CONFLICT,
                "advertisement.invalidStatus"
            );
        }

        var item = settings.findById(id)
            .orElseGet(AdvertisementDisplaySettings::new);

        item.advertisementId = id;
        item.homeBanner = input.homeBanner();
        item.betweenCategories = input.betweenCategories();
        item.betweenProducts = input.betweenProducts();
        item.productDetail = input.productDetail();
        item.homePopup = input.homePopup();
        item.searchResults = input.searchResults();

        item.closeDelaySeconds = input.closeDelaySeconds();

        if (input.popupFrequency() != null) {
            item.popupFrequency =
                AdvertisementDisplaySettings.PopupFrequency.valueOf(
                    input.popupFrequency().name()
                );
        }

        if (input.popupIntervalMinutes() != null) {
            int minutes = input.popupIntervalMinutes();

            if (minutes < 1 || minutes > 1440) {
                throw new AuthException(
                    HttpStatus.BAD_REQUEST,
                    "advertisement.invalidStatus"
                );
            }

            item.popupIntervalMinutes = minutes;
        }

        item.contentMode =
            AdvertisementDisplaySettings.ContentMode.valueOf(
                input.contentMode().name()
            );

        item.updatedAt = Instant.now();

        return view(settings.save(item));
    }

    private Advertisement requireAdvertisement(UUID id) {
        return advertisements.findById(id)
            .orElseThrow(() -> new AuthException(
                HttpStatus.NOT_FOUND,
                "advertisement.notFound"
            ));
    }

    private AdvertisementDisplayDto.View view(
        AdvertisementDisplaySettings item
    ) {
        return new AdvertisementDisplayDto.View(
            item.homeBanner,
            item.betweenCategories,
            item.betweenProducts,
            item.productDetail,
            item.homePopup,
            item.searchResults,
            item.closeDelaySeconds,
            AdvertisementDisplayDto.ContentMode.valueOf(
                item.contentMode.name()
            ),
            AdvertisementDisplayDto.PopupFrequency.valueOf(
                item.popupFrequency.name()
            ),
            item.popupIntervalMinutes
        );
    }
}