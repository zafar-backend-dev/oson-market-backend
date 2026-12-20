package uz.osonmarket.advertising.admin;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdvertisementHtmlPublicationPolicyTest {

    private AdvertisementCreative html(String content) {
        var creative = new AdvertisementCreative();

        creative.format =
            AdvertisementCreative.Format.HTML;

        creative.htmlContent = content;

        return creative;
    }

    @Test
    void acceptsValidHtml() {
        assertNotNull(
            AdvertisementHtmlPublicationPolicy
                .validatedContent(html("<div>Banner</div>"))
        );
    }

    @Test
    void rejectsMissingCreative() {
        assertNull(
            AdvertisementHtmlPublicationPolicy
                .validatedContent(null)
        );
    }

    @Test
    void rejectsMissingFormat() {
        var creative = html("<div>Banner</div>");
        creative.format = null;

        assertNull(
            AdvertisementHtmlPublicationPolicy
                .validatedContent(creative)
        );
    }

    @Test
    void rejectsMissingContent() {
        assertNull(
            AdvertisementHtmlPublicationPolicy
                .validatedContent(html(null))
        );
    }

    @Test
    void rejectsBlankContent() {
        assertNull(
            AdvertisementHtmlPublicationPolicy
                .validatedContent(html("   "))
        );
    }

    @Test
    void rejectsUnexpectedMedia() {
        var creative = html("<div>Banner</div>");
        creative.mediaId = UUID.randomUUID();

        assertNull(
            AdvertisementHtmlPublicationPolicy
                .validatedContent(creative)
        );
    }

    @Test
    void rejectsImageFormat() {
        var creative = html("<div>Banner</div>");

        creative.format =
            AdvertisementCreative.Format.IMAGE;

        assertNull(
            AdvertisementHtmlPublicationPolicy
                .validatedContent(creative)
        );
    }

    @Test
    void rejectsLegacyScript() {
        assertNull(
            AdvertisementHtmlPublicationPolicy
                .validatedContent(
                    html("<script>alert(1)</script>")
                )
        );
    }

    @Test
    void rejectsLegacyExternalCss() {
        assertNull(
            AdvertisementHtmlPublicationPolicy
                .validatedContent(html(
                    "<style>.banner{background:"
                    + "url(https://example.com/a.png)}"
                    + "</style><div>Banner</div>"
                ))
        );
    }

    @Test
    void normalizesLegacyMetadata() {
        String content =
            "<html><head><meta charset='UTF-8'>"
            + "</head><body><!-- comment -->"
            + "<div>Banner</div></body></html>";

        String result =
            AdvertisementHtmlPublicationPolicy
                .validatedContent(html(content));

        assertNotNull(result);
        assertFalse(result.contains("<meta"));
        assertFalse(result.contains("<!--"));
    }

    @Test
    void doesNotModifyStoredCreative() {
        String content = "<div>Banner</div>";
        var creative = html(content);

        AdvertisementHtmlPublicationPolicy
            .validatedContent(creative);

        assertEquals(content, creative.htmlContent);
    }

    @Test
    void rejectsOversizedContent() {
        assertNull(
            AdvertisementHtmlPublicationPolicy
                .validatedContent(html("a".repeat(262145)))
        );
    }

    @Test
    void rejectsLegacyMetaRedirect() {
        assertNull(
            AdvertisementHtmlPublicationPolicy
                .validatedContent(html(
                    "<meta http-equiv='refresh' "
                    + "content='0;url=https://example.com'>"
                ))
        );
    }

    @Test
    void acceptsValidatedAnimation() {
        String content =
            "<style>"
            + "@keyframes fade{from{opacity:0}to{opacity:1}}"
            + ".banner{animation:fade 1s ease}"
            + "</style><div class='banner'>Banner</div>";

        String result =
            AdvertisementHtmlPublicationPolicy
                .validatedContent(html(content));

        assertNotNull(result);
        assertTrue(result.contains("@keyframes"));
    }
}