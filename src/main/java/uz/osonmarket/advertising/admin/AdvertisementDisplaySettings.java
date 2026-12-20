package uz.osonmarket.advertising.admin;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "advertisement_display_settings")
class AdvertisementDisplaySettings {

    enum ContentMode {
        UNIVERSAL,
        LOCALIZED
    }

    @Id
    @Column(name = "advertisement_id")
    UUID advertisementId;

    @Column(nullable = false)
    boolean homeBanner;

    @Column(nullable = false)
    boolean betweenCategories;

    @Column(nullable = false)
    boolean betweenProducts;

    @Column(nullable = false)
    boolean productDetail;


    @Column(nullable = false)
    boolean homePopup;

    @Column(nullable = false)
    boolean searchResults;

    @Column(nullable = false)
    int closeDelaySeconds;

    enum PopupFrequency {
        SESSION,
        DAILY,
        APP_LAUNCH,
        INTERVAL
    }

    @Enumerated(EnumType.STRING)
    @Column(name = "popup_frequency", nullable = false, length = 16)
    PopupFrequency popupFrequency = PopupFrequency.SESSION;

    @Column(name = "popup_interval_minutes", nullable = false)
    int popupIntervalMinutes = 60;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    ContentMode contentMode = ContentMode.UNIVERSAL;

    @Column(nullable = false)
    Instant updatedAt = Instant.now();

    enum AudienceMode {
        DISABLED,
        TEST_ONLY,
        ALL_USERS
    }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    AudienceMode audienceMode = AudienceMode.DISABLED;

    @Column(name = "test_user_id")
    UUID testUserId;

    @Column(nullable = false)
    Instant audienceUpdatedAt = Instant.now();

    UUID audienceUpdatedBy;

    boolean isVisibleTo(UUID authenticatedUserId) {
        if (audienceMode == null) {
            return false;
        }

        return switch (audienceMode) {
            case DISABLED -> false;
            case TEST_ONLY ->
                authenticatedUserId != null
                && testUserId != null
                && testUserId.equals(authenticatedUserId);
            case ALL_USERS -> true;
        };
    }
}