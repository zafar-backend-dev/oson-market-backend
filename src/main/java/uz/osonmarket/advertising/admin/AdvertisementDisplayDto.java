package uz.osonmarket.advertising.admin;

import jakarta.validation.constraints.*;

public final class AdvertisementDisplayDto {

    private AdvertisementDisplayDto() {}

    public enum ContentMode {
        UNIVERSAL,
        LOCALIZED
    }

    public enum PopupFrequency {
        SESSION,
        DAILY,
        APP_LAUNCH,
        INTERVAL
    }

    public record Input(
        boolean homeBanner,
        boolean betweenCategories,
        boolean betweenProducts,
        boolean productDetail,
        boolean homePopup,
        boolean searchResults,

        @NotNull @Min(0) @Max(60)
        Integer closeDelaySeconds,

        @NotNull
        ContentMode contentMode,

        PopupFrequency popupFrequency,

        @Min(1) @Max(1440)
        Integer popupIntervalMinutes
    ) {
        public Input(
            boolean homeBanner,
            boolean betweenCategories,
            boolean betweenProducts,
            boolean productDetail,
            boolean homePopup,
            boolean searchResults,
            Integer closeDelaySeconds,
            ContentMode contentMode
        ) {
            this(
                homeBanner,
                betweenCategories,
                betweenProducts,
                productDetail,
                homePopup,
                searchResults,
                closeDelaySeconds,
                contentMode,
                null,
                null
            );
        }
    }

    public record View(
        boolean homeBanner,
        boolean betweenCategories,
        boolean betweenProducts,
        boolean productDetail,
        boolean homePopup,
        boolean searchResults,
        int closeDelaySeconds,
        ContentMode contentMode,
        PopupFrequency popupFrequency,
        int popupIntervalMinutes
    ) {
        public View(
            boolean homeBanner,
            boolean betweenCategories,
            boolean betweenProducts,
            boolean productDetail,
            boolean homePopup,
            boolean searchResults,
            int closeDelaySeconds,
            ContentMode contentMode
        ) {
            this(
                homeBanner,
                betweenCategories,
                betweenProducts,
                productDetail,
                homePopup,
                searchResults,
                closeDelaySeconds,
                contentMode,
                PopupFrequency.SESSION,
                60
            );
        }
    }
}