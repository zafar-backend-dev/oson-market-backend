package uz.osonmarket.advertising.admin;

final class AdvertisementHtmlPublicationPolicy {

    private AdvertisementHtmlPublicationPolicy() {}

    static String validatedContent(
            AdvertisementCreative creative) {

        if (creative == null
                || creative.format
                    != AdvertisementCreative.Format.HTML
                || creative.mediaId != null
                || creative.htmlContent == null
                || creative.htmlContent.isBlank()) {
            return null;
        }

        try {
            return AdvertisementHtmlPolicy.normalizeHtml(
                creative.htmlContent
            );
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}