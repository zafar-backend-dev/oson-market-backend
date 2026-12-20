package uz.osonmarket.advertising.admin;

import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class AdvertisementVisibilityPolicy {

    enum Placement {
        HOME_BANNER,
        BETWEEN_CATEGORIES,
        BETWEEN_PRODUCTS,
        PRODUCT_DETAIL,
        HOME_POPUP,
        SEARCH_RESULTS
    }

    boolean allows(
            Advertisement ad,
            AdvertisementDisplaySettings settings,
            AdvertisementModel.Channel channel,
            Placement placement,
            UUID authenticatedUserId,
            Instant now) {

        if (ad == null || settings == null
                || channel == null || placement == null
                || now == null || ad.id == null
                || !ad.id.equals(settings.advertisementId)) {
            return false;
        }

        if (ad.status != AdvertisementModel.Status.PUBLISHED) {
            return false;
        }

        if (ad.startsAt != null
                && now.isBefore(ad.startsAt)) {
            return false;
        }

        if (ad.endsAt != null
                && !now.isBefore(ad.endsAt)) {
            return false;
        }

        if (channel == AdvertisementModel.Channel.WEB
                && !ad.webEnabled) {
            return false;
        }

        if (channel == AdvertisementModel.Channel.APP
                && !ad.appEnabled) {
            return false;
        }

        if (!settings.isVisibleTo(authenticatedUserId)) {
            return false;
        }

        return switch (placement) {
            case HOME_BANNER -> settings.homeBanner;
            case BETWEEN_CATEGORIES -> settings.betweenCategories;
            case BETWEEN_PRODUCTS -> settings.betweenProducts;
            case PRODUCT_DETAIL -> settings.productDetail;
            case HOME_POPUP -> settings.homePopup;
            case SEARCH_RESULTS -> settings.searchResults;
        };
    }
}