package uz.osonmarket.advertising.admin;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.UUID;

public final class AdvertisementAudienceDto {

    private AdvertisementAudienceDto() {}

    public enum Mode {
        DISABLED,
        TEST_ONLY,
        ALL_USERS
    }

    public record Input(
        @NotNull Mode mode,
        @Email @Size(max = 254) String email,
        boolean confirmPublic
    ) {}

    public record View(
        Mode mode,
        UUID testUserId,
        String email,
        Instant updatedAt,
        UUID updatedBy
    ) {}
}