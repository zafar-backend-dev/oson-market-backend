package uz.osonmarket.advertising.admin;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class AdvertisementPackageId implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum LocaleSlot {
        UNIVERSAL, UZ, RU
    }

    @Column(name = "advertisement_id", nullable = false)
    private UUID advertisementId;

    @Enumerated(EnumType.STRING)
    @Column(name = "locale", nullable = false, length = 16)
    private LocaleSlot locale;

    protected AdvertisementPackageId() {}

    public AdvertisementPackageId(
            UUID advertisementId,
            LocaleSlot locale) {

        this.advertisementId =
            Objects.requireNonNull(advertisementId);

        this.locale = Objects.requireNonNull(locale);
    }

    public UUID getAdvertisementId() {
        return advertisementId;
    }

    public LocaleSlot getLocale() {
        return locale;
    }

    @Override
    public boolean equals(Object other) {

        if (this == other) {
            return true;
        }

        if (!(other instanceof AdvertisementPackageId id)) {
            return false;
        }

        return Objects.equals(
                advertisementId, id.advertisementId)
            && locale == id.locale;
    }

    @Override
    public int hashCode() {
        return Objects.hash(advertisementId, locale);
    }
}