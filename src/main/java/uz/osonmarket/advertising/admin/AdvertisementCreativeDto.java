package uz.osonmarket.advertising.admin;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.UUID;

public final class AdvertisementCreativeDto {

    private AdvertisementCreativeDto() {}

    public enum LocaleSlot {
        UNIVERSAL, UZ, RU
    }

    public enum Format {
        IMAGE, VIDEO, HTML
    }

    public record Input(
        @NotNull LocaleSlot locale,
        @NotNull Format format,
        @Size(max = 262144) String htmlContent
    ) {}

    public record View(
        UUID advertisementId,
        LocaleSlot locale,
        Format format,
        AdvertisementModel.Media media,
        String htmlContent,
        Instant createdAt,
        Instant updatedAt
    ) {}
}