package uz.osonmarket.advertising.admin;

import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdvertisementAudienceSecurityTest {

    private final UUID targetUser = UUID.randomUUID();
    private final UUID otherUser = UUID.randomUUID();

    private AdvertisementDisplaySettings settings() {
        return new AdvertisementDisplaySettings();
    }

    private AdvertisementDisplaySettings testOnly() {
        var item = settings();
        item.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.TEST_ONLY;
        item.testUserId = targetUser;
        return item;
    }

    @Test
    void defaultAudienceIsDisabled() {
        assertEquals(
            AdvertisementDisplaySettings.AudienceMode.DISABLED,
            settings().audienceMode
        );
    }

    @Test
    void disabledRejectsAuthenticatedUser() {
        assertFalse(settings().isVisibleTo(targetUser));
    }

    @Test
    void disabledRejectsGuest() {
        assertFalse(settings().isVisibleTo(null));
    }

    @Test
    void testAudienceAllowsSelectedAccount() {
        assertTrue(testOnly().isVisibleTo(targetUser));
    }

    @Test
    void testAudienceRejectsOtherAccount() {
        assertFalse(testOnly().isVisibleTo(otherUser));
    }

    @Test
    void testAudienceRejectsGuest() {
        assertFalse(testOnly().isVisibleTo(null));
    }

    @Test
    void missingTargetRejectsEveryone() {
        var item = testOnly();
        item.testUserId = null;

        assertFalse(item.isVisibleTo(targetUser));
        assertFalse(item.isVisibleTo(otherUser));
        assertFalse(item.isVisibleTo(null));
    }

    @Test
    void invalidAudienceFailsClosed() {
        var item = settings();
        item.audienceMode = null;

        assertFalse(item.isVisibleTo(targetUser));
        assertFalse(item.isVisibleTo(null));
    }

    @Test
    void publicAudienceAllowsAuthenticatedUsers() {
        var item = settings();
        item.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.ALL_USERS;

        assertTrue(item.isVisibleTo(targetUser));
        assertTrue(item.isVisibleTo(otherUser));
    }

    @Test
    void publicAudienceAllowsGuest() {
        var item = settings();
        item.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.ALL_USERS;

        assertTrue(item.isVisibleTo(null));
    }

    @Test
    void disablingTestAudienceRevokesAccess() {
        var item = testOnly();

        assertTrue(item.isVisibleTo(targetUser));

        item.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.DISABLED;
        item.testUserId = null;

        assertFalse(item.isVisibleTo(targetUser));
    }

    @Test
    void changingTestAccountRevokesPreviousAccess() {
        var item = testOnly();

        item.testUserId = otherUser;

        assertFalse(item.isVisibleTo(targetUser));
        assertTrue(item.isVisibleTo(otherUser));
    }
}