package uz.osonmarket.advertising.admin;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AdvertisementPackageResourcePolicyTest {

    private Map<String, byte[]> files(String html) {

        Map<String, byte[]> result = new HashMap<>();

        result.put("index.html", bytes(html));
        result.put("style.css", bytes("body{margin:0}"));
        result.put("script.js", bytes("const x = 1;"));
        result.put("banner.png", new byte[]{1});
        result.put("banner.mp4", new byte[]{1});
        result.put("images/logo.jpg", new byte[]{1});

        return result;
    }

    private byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private void accepts(String html) {
        assertDoesNotThrow(() ->
            AdvertisementPackageResourcePolicy
                .validateResources(files(html)));
    }

    private void rejects(String html) {
        assertThrows(IllegalArgumentException.class, () ->
            AdvertisementPackageResourcePolicy
                .validateResources(files(html)));
    }

    @Test
    void acceptsLocalStylesheet() {
        accepts("<link rel='stylesheet' href='style.css'>");
    }

    @Test
    void acceptsLocalImage() {
        accepts("<img src='banner.png' alt='Banner'>");
    }

    @Test
    void acceptsNestedImage() {
        accepts("<img src='images/logo.jpg'>");
    }

    @Test
    void acceptsLocalVideo() {
        accepts("""
            <video autoplay muted loop playsinline>
                <source src="banner.mp4" type="video/mp4">
            </video>
            """);
    }

    @Test
    void acceptsLocalScriptReferenceOnly() {
        accepts("<script src='script.js'></script>");
    }

    @Test
    void acceptsVideoPoster() {
        accepts("""
            <video src="banner.mp4" poster="banner.png">
            </video>
            """);
    }

    @Test
    void rejectsMissingFile() {
        rejects("<img src='missing.png'>");
    }

    @Test
    void rejectsWrongFileType() {
        rejects("<img src='script.js'>");
    }

    @Test
    void rejectsExternalImage() {
        rejects("<img src='https://example.com/banner.png'>");
    }

    @Test
    void rejectsExternalScript() {
        rejects("<script src='https://example.com/a.js'></script>");
    }

    @Test
    void rejectsExternalStylesheet() {
        rejects("<link rel='stylesheet' href='https://example.com/a.css'>");
    }

    @Test
    void rejectsTraversal() {
        rejects("<img src='../banner.png'>");
    }

    @Test
    void rejectsEncodedPath() {
        rejects("<img src='%2e%2e/banner.png'>");
    }

    @Test
    void rejectsInlineScript() {
        rejects("<script>alert(1)</script>");
    }

    @Test
    void rejectsEventHandler() {
        rejects("<img src='banner.png' onload='alert(1)'>");
    }

    @Test
    void rejectsIframe() {
        rejects("<iframe src='index.html'></iframe>");
    }

    @Test
    void rejectsMetaRedirect() {
        rejects("<meta http-equiv='refresh' content='0;url=https://example.com'>");
    }

    @Test
    void rejectsExternalCssResource() {
        var data = files("<link rel='stylesheet' href='style.css'>");

        data.put("style.css", bytes(
            "body{background:url(https://example.com/a.png)}"
        ));

        assertThrows(IllegalArgumentException.class, () ->
            AdvertisementPackageResourcePolicy
                .validateResources(data));
    }

    @Test
    void rejectsAdditionalHtmlPage() {
        var data = files("<div>Banner</div>");
        data.put("other.html", bytes("<div>Other</div>"));

        assertThrows(IllegalArgumentException.class, () ->
            AdvertisementPackageResourcePolicy
                .validateResources(data));
    }

    @Test
    void acceptsViewport() {
        accepts("""
            <meta name="viewport"
                content="width=device-width, initial-scale=1.0">
            <div>Banner</div>
            """);
    }
}