package uz.osonmarket.advertising.admin;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

public class AdvertisementCreativeId implements Serializable {

    private UUID advertisementId;
    private AdvertisementCreative.LocaleSlot locale;

    public AdvertisementCreativeId() {}

    public AdvertisementCreativeId(
        UUID advertisementId,
        AdvertisementCreative.LocaleSlot locale
    ) {
        this.advertisementId = advertisementId;
        this.locale = locale;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;

        if (!(other instanceof AdvertisementCreativeId id)) {
            return false;
        }

        return Objects.equals(advertisementId, id.advertisementId)
            && locale == id.locale;
    }

    @Override
    public int hashCode() {
        return Objects.hash(advertisementId, locale);
    }
}