package uz.osonmarket.advertising.admin;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AdvertisementVisibilityPolicyTest {

    private final AdvertisementVisibilityPolicy policy =
        new AdvertisementVisibilityPolicy();

    private final Instant now =
        Instant.parse("2026-12-05T10:00:00Z");

    private Advertisement ad;
    private AdvertisementDisplaySettings settings;
    private UUID user;

    @BeforeEach
    void setup() {
        user = UUID.randomUUID();

        ad = new Advertisement();
        ad.id = UUID.randomUUID();
        ad.status = AdvertisementModel.Status.PUBLISHED;
        ad.webEnabled = true;
        ad.appEnabled = true;

        settings = new AdvertisementDisplaySettings();
        settings.advertisementId = ad.id;
        settings.homePopup = true;
        settings.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.TEST_ONLY;
        settings.testUserId = user;
    }

    private boolean visible(UUID id) {
        return policy.allows(
            ad, settings,
            AdvertisementModel.Channel.WEB,
            AdvertisementVisibilityPolicy.Placement.HOME_POPUP,
            id, now
        );
    }

    @Test
    void selectedAccountAllowed() {
        assertTrue(visible(user));
    }

    @Test
    void otherAccountDenied() {
        assertFalse(visible(UUID.randomUUID()));
    }

    @Test
    void guestDeniedInTestMode() {
        assertFalse(visible(null));
    }

    @Test
    void disabledAudienceDenied() {
        settings.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.DISABLED;
        assertFalse(visible(user));
    }

    @Test
    void publicAudienceAllowsGuest() {
        settings.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.ALL_USERS;
        assertTrue(visible(null));
    }

    @Test
    void draftDenied() {
        ad.status = AdvertisementModel.Status.DRAFT;
        assertFalse(visible(user));
    }

    @Test
    void pausedDenied() {
        ad.status = AdvertisementModel.Status.PAUSED;
        assertFalse(visible(user));
    }

    @Test
    void archivedDenied() {
        ad.status = AdvertisementModel.Status.ARCHIVED;
        assertFalse(visible(user));
    }

    @Test
    void futureAdvertisementDenied() {
        ad.startsAt = now.plusSeconds(1);
        assertFalse(visible(user));
    }

    @Test
    void expiredAdvertisementDenied() {
        ad.endsAt = now.minusSeconds(1);
        assertFalse(visible(user));
    }

    @Test
    void exactExpiryDenied() {
        ad.endsAt = now;
        assertFalse(visible(user));
    }

    @Test
    void exactStartAllowed() {
        ad.startsAt = now;
        assertTrue(visible(user));
    }

    @Test
    void disabledWebsiteDenied() {
        ad.webEnabled = false;
        assertFalse(visible(user));
    }

    @Test
    void disabledAndroidDenied() {
        ad.appEnabled = false;

        assertFalse(policy.allows(
            ad, settings,
            AdvertisementModel.Channel.APP,
            AdvertisementVisibilityPolicy.Placement.HOME_POPUP,
            user, now
        ));
    }

    @Test
    void androidAllowed() {
        assertTrue(policy.allows(
            ad, settings,
            AdvertisementModel.Channel.APP,
            AdvertisementVisibilityPolicy.Placement.HOME_POPUP,
            user, now
        ));
    }

    @Test
    void disabledPlacementDenied() {
        settings.homePopup = false;
        assertFalse(visible(user));
    }

    @Test
    void mismatchedAdvertisementDenied() {
        settings.advertisementId = UUID.randomUUID();
        assertFalse(visible(user));
    }

    @Test
    void missingSettingsDenied() {
        settings = null;
        assertFalse(visible(user));
    }

    @Test
    void allSixPlacementsSupported() {
        settings.homeBanner = true;
        settings.betweenCategories = true;
        settings.betweenProducts = true;
        settings.productDetail = true;
        settings.homePopup = true;
        settings.searchResults = true;

        for (var placement :
                AdvertisementVisibilityPolicy.Placement.values()) {

            assertTrue(policy.allows(
                ad, settings,
                AdvertisementModel.Channel.WEB,
                placement, user, now
            ));
        }
    }

    @Test
    void missingTestAccountDenied() {
        settings.testUserId = null;
        assertFalse(visible(user));
    }
}