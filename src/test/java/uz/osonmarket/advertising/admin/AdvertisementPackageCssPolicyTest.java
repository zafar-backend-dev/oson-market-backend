package uz.osonmarket.advertising.admin;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AdvertisementPackageCssPolicyTest {

    private Map<String, byte[]> files(String css) {
        Map<String, byte[]> result = new HashMap<>();

        result.put("index.html",
            "<link rel='stylesheet' href='style.css'>"
                .getBytes(StandardCharsets.UTF_8));

        result.put("style.css",
            css.getBytes(StandardCharsets.UTF_8));

        result.put("banner.png", new byte[]{1});
        result.put("images/logo.jpg", new byte[]{1});
        result.put("video.mp4", new byte[]{1});

        return result;
    }

    private void accepts(String css) {
        assertDoesNotThrow(() ->
            AdvertisementPackageResourcePolicy
                .validateResources(files(css)));
    }

    private void rejects(String css) {
        assertThrows(IllegalArgumentException.class, () ->
            AdvertisementPackageResourcePolicy
                .validateResources(files(css)));
    }

    @Test
    void acceptsLocalBackground() {
        accepts(".banner{background:url(banner.png)}");
    }

    @Test
    void acceptsQuotedImage() {
        accepts(".banner{background-image:url('banner.png')}");
    }

    @Test
    void acceptsNestedImage() {
        accepts(".banner{background-image:url(\"images/logo.jpg\")}");
    }

    @Test
    void acceptsMultipleImages() {
        accepts(".banner{background-image:"
            + "url(banner.png),url(images/logo.jpg)}");
    }

    @Test
    void acceptsMediaQuery() {
        accepts("@media(max-width:600px){"
            + ".banner{background:url(banner.png)}}");
    }

    @Test
    void rejectsMissingImage() {
        rejects(".banner{background:url(missing.png)}");
    }

    @Test
    void rejectsExternalImage() {
        rejects(".banner{background:url(https://example.com/a.png)}");
    }

    @Test
    void rejectsProtocolRelativeUrl() {
        rejects(".banner{background:url(//example.com/a.png)}");
    }

    @Test
    void rejectsAbsolutePath() {
        rejects(".banner{background:url(/banner.png)}");
    }

    @Test
    void rejectsTraversal() {
        rejects(".banner{background:url(../banner.png)}");
    }

    @Test
    void rejectsEncodedPath() {
        rejects(".banner{background:url(%2e%2e/banner.png)}");
    }

    @Test
    void rejectsVideoAsBackground() {
        rejects(".banner{background:url(video.mp4)}");
    }

    @Test
    void rejectsDataUrl() {
        rejects(".banner{background:url(data:image/png;base64,AAAA)}");
    }

    @Test
    void rejectsImport() {
        rejects("@import 'style.css';");
    }

    @Test
    void rejectsCustomPropertyUrl() {
        rejects(".banner{--image:url(banner.png)}");
    }

    @Test
    void rejectsCursorUrl() {
        rejects(".banner{cursor:url(banner.png),auto}");
    }

    @Test
    void acceptsPackageInlineStyle() {
        var data = files("body{margin:0}");

        data.put("index.html",
            "<div style='background:url(banner.png)'>Banner</div>"
                .getBytes(StandardCharsets.UTF_8));

        assertDoesNotThrow(() ->
            AdvertisementPackageResourcePolicy
                .validateResources(data));
    }

    @Test
    void acceptsPackageStyleElement() {
        var data = files("body{margin:0}");

        data.put("index.html",
            "<style>.banner{background:url(banner.png)}</style>"
                .getBytes(StandardCharsets.UTF_8));

        assertDoesNotThrow(() ->
            AdvertisementPackageResourcePolicy
                .validateResources(data));
    }

    @Test
    void standaloneStylesheetStillRejectsLocalUrl() {
        assertFalse(AdvertisementCssPolicy.allowsStylesheet(
            ".banner{background:url(banner.png)}"
        ));
    }

    @Test
    void standaloneInlineStyleStillRejectsLocalUrl() {
        assertFalse(AdvertisementCssPolicy.allowsInlineStyle(
            "background:url(banner.png)"
        ));
    }
}