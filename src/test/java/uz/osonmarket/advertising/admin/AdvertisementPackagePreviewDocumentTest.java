package uz.osonmarket.advertising.admin;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdvertisementPackagePreviewDocumentTest {

    private AdvertisementPackagePreparationService.PreviewResource
            resource(String path, String type, byte[] bytes) {

        return new AdvertisementPackagePreparationService
            .PreviewResource(path, type, bytes);
    }

    private String render(String html) {

        var metadata =
            new AdvertisementPackagePreparationService
                .PreparedPackage(
                    UUID.randomUUID(),
                    AdvertisementPackageId.LocaleSlot.UNIVERSAL,
                    "0".repeat(64),
                    html,
                    List.of(),
                    0,
                    false
                );

        var resources = Map.of(
            "banner.png",
            resource(
                "banner.png",
                "image/png",
                new byte[]{1, 2, 3}
            ),
            "video.mp4",
            resource(
                "video.mp4",
                "video/mp4",
                new byte[]{4, 5, 6}
            ),
            "style.css",
            resource(
                "style.css",
                "text/css",
                ".banner{background:url(banner.png)}"
                    .getBytes(StandardCharsets.UTF_8)
            )
        );

        return AdvertisementPackagePreviewDocument.build(
            new AdvertisementPackagePreparationService
                .PreviewPackage(metadata, resources)
        );
    }

    private Document document(String html) {
        return Jsoup.parse(render(html));
    }

    @Test
    void preservesContent() {

        var result = document(
            "<h1>Oson Market</h1><p>Sale</p>"
        );

        assertEquals(
            "Oson Market",
            result.selectFirst("h1").text()
        );

        assertEquals(
            "Sale",
            result.selectFirst("p").text()
        );
    }

    @Test
    void preservesLanguageAndClasses() {

        var result = document("""
            <html lang="uz">
            <body class="banner">
                <div id="offer">Sale</div>
            </body>
            </html>
            """);

        assertEquals(
            "uz",
            result.selectFirst("html").attr("lang")
        );

        assertTrue(result.body().hasClass("banner"));
        assertNotNull(result.selectFirst("#offer"));
    }

    @Test
    void addsRestrictiveCsp() {

        var result = document("<div>Sale</div>");

        var policy = result.selectFirst(
            "meta[http-equiv=Content-Security-Policy]"
        );

        assertNotNull(policy);

        String value = policy.attr("content");

        for (String directive : List.of(
                "default-src 'none'",
                "script-src 'none'",
                "connect-src 'none'",
                "object-src 'none'",
                "frame-src 'none'",
                "form-action 'none'",
                "base-uri 'none'")) {

            assertTrue(value.contains(directive));
        }
    }

    @Test
    void embedsStylesheet() {

        var result = document("""
            <html>
            <head>
                <link rel="stylesheet" href="style.css">
            </head>
            <body>
                <div class="banner">Sale</div>
            </body>
            </html>
            """);

        assertTrue(result.select("link").isEmpty());

        assertTrue(
            result.selectFirst("style").data()
                .contains("data:image/png;base64,AQID")
        );
    }

    @Test
    void embedsStyleElement() {

        var result = document("""
            <style>
                .banner{background:url(banner.png)}
            </style>
            <div class="banner">Sale</div>
            """);

        assertTrue(
            result.selectFirst("style").data()
                .contains("data:image/png;base64,AQID")
        );
    }

    @Test
    void embedsInlineStyle() {

        var result = document("""
            <div style="background:url(banner.png)">
                Sale
            </div>
            """);

        assertTrue(
            result.selectFirst("div").attr("style")
                .contains("data:image/png;base64,AQID")
        );
    }

    @Test
    void embedsImage() {

        var result = document(
            "<img src='banner.png' alt='Banner'>"
        );

        var image = result.selectFirst("img");

        assertEquals(
            "data:image/png;base64,AQID",
            image.attr("src")
        );

        assertEquals("Banner", image.attr("alt"));
    }

    @Test
    void embedsVideoAndPoster() {

        var result = document("""
            <video src="video.mp4"
                   poster="banner.png"
                   controls autoplay loop>
            </video>
            """);

        var video = result.selectFirst("video");

        assertEquals(
            "data:video/mp4;base64,BAUG",
            video.attr("src")
        );

        assertEquals(
            "data:image/png;base64,AQID",
            video.attr("poster")
        );

        assertTrue(video.hasAttr("muted"));
        assertTrue(video.hasAttr("playsinline"));
        assertTrue(video.hasAttr("controls"));
        assertTrue(video.hasAttr("loop"));
    }

    @Test
    void embedsVideoSource() {

        var result = document("""
            <video controls>
                <source src="video.mp4">
            </video>
            """);

        var source = result.selectFirst("video source");

        assertEquals(
            "data:video/mp4;base64,BAUG",
            source.attr("src")
        );

        assertEquals("video/mp4", source.attr("type"));
    }

    @Test
    void removesScripts() {

        var result = document("""
            <html>
            <head>
                <script src="script.js"></script>
            </head>
            <body>
                <script>alert(1)</script>
                <div>Sale</div>
            </body>
            </html>
            """);

        assertTrue(result.select("script").isEmpty());
        assertFalse(result.outerHtml().contains("alert(1)"));
    }

    @Test
    void removesEventHandlers() {

        var result = document("""
            <div onclick="alert(1)">
                <img src="banner.png" onerror="alert(2)">
            </div>
            """);

        assertTrue(
            result.select("[onclick],[onerror]").isEmpty()
        );
    }

    @Test
    void preservesButtonWithoutScript() {

        var result = document("""
            <button type="submit" onclick="alert(1)">
                Open
            </button>
            """);

        var button = result.selectFirst("button");

        assertEquals("button", button.attr("type"));
        assertEquals("Open", button.text());
        assertFalse(button.hasAttr("onclick"));
    }

    @Test
    void removesUploadedRedirectMetadata() {

        var result = document("""
            <html>
            <head>
                <meta http-equiv="refresh"
                      content="0;url=https://example.com">
                <base href="https://example.com">
            </head>
            <body>Sale</body>
            </html>
            """);

        assertTrue(
            result.select("meta[http-equiv=refresh]")
                .isEmpty()
        );

        assertTrue(result.select("base").isEmpty());

        assertFalse(
            result.outerHtml().contains("example.com")
        );
    }

    @Test
    void rejectsExternalImage() {

        assertThrows(
            IllegalArgumentException.class,
            () -> render(
                "<img src='https://example.com/a.png'>"
            )
        );
    }

    @Test
    void rejectsMissingImage() {

        assertThrows(
            IllegalArgumentException.class,
            () -> render("<img src='missing.png'>")
        );
    }

    @Test
    void rejectsIframe() {

        assertThrows(
            IllegalArgumentException.class,
            () -> render(
                "<iframe src='https://example.com'></iframe>"
            )
        );
    }

    @Test
    void rejectsForm() {

        assertThrows(
            IllegalArgumentException.class,
            () -> render("<form><button>Send</button></form>")
        );
    }

    @Test
    void rejectsExternalStylesheet() {

        assertThrows(
            IllegalArgumentException.class,
            () -> render("""
                <link rel="stylesheet"
                      href="https://example.com/style.css">
                """)
        );
    }

    @Test
    void preservesTextWithoutCreatingScript() {

        var result = document("""
            <p>&lt;script&gt;alert(1)&lt;/script&gt;</p>
            """);

        assertTrue(result.select("script").isEmpty());

        assertEquals(
            "<script>alert(1)</script>",
            result.selectFirst("p").text()
        );
    }

    @Test
    void removesComments() {

        String result = render(
            "<!-- hidden-marker --><div>Sale</div>"
        );

        assertFalse(result.contains("hidden-marker"));
    }
}