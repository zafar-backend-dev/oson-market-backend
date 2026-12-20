package uz.osonmarket.advertising.admin;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdvertisementHtmlPolicyTest {

    @Test
    void acceptsBasicBanner() {
        assertTrue(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<section class='banner'><h1>Oson Market</h1>"
            + "<p>50% chegirma</p></section>"
        ));
    }

    @Test
    void acceptsRussianContent() {
        assertTrue(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<div lang='ru'><h2>Скидка 50%</h2></div>"
        ));
    }

    @Test
    void acceptsStyleStructure() {
        assertTrue(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<style>@keyframes fade{from{opacity:0}"
            + "to{opacity:1}}</style>"
            + "<div style='color:green'>Banner</div>"
        ));
    }

    @Test
    void rejectsScript() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<script>alert(1)</script><div>Banner</div>"
        ));
    }

    @Test
    void rejectsEventHandler() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<div onclick='alert(1)'>Banner</div>"
        ));
    }

    @Test
    void rejectsIframe() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<iframe src='https://example.com'></iframe>"
        ));
    }

    @Test
    void rejectsExternalImage() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<img src='https://example.com/image.png'>"
        ));
    }

    @Test
    void rejectsForm() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<form><input name='password'></form>"
        ));
    }

    @Test
    void rejectsMetaRedirect() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<meta http-equiv='refresh' content='0;url=https://example.com'>"
        ));
    }

    @Test
    void rejectsSvg() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<svg><circle r='10'/></svg>"
        ));
    }

    @Test
    void rejectsObject() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<object data='https://example.com'></object>"
        ));
    }

    @Test
    void rejectsDirectLink() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<a href='https://example.com'>Open</a>"
        ));
    }

    @Test
    void rejectsEmptyContent() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(null));
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(" "));
    }

    @Test
    void rejectsOversizedContent() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "a".repeat(262145)
        ));
    }

    @Test
    void rejectsTooManyElements() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<div></div>".repeat(2001)
        ));
    }

    @Test
    void acceptsUtf8Meta() {
        assertTrue(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<meta charset='UTF-8'><div>Banner</div>"
        ));
    }

    @Test
    void acceptsStandardViewport() {
        assertTrue(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<meta name='viewport' "
            + "content='width=device-width, initial-scale=1'>"
            + "<div>Banner</div>"
        ));
    }

    @Test
    void rejectsMetaWithExtraAttributes() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<meta charset='UTF-8' onclick='alert(1)'>"
        ));
    }

    @Test
    void rejectsCustomCharset() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<meta charset='UTF-7'>"
        ));
    }

    @Test
    void rejectsUnknownMeta() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<meta name='custom' content='value'>"
        ));
    }

    @Test
    void rejectsMetaCsp() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<meta http-equiv='Content-Security-Policy' "
            + "content='default-src *'>"
        ));
    }

    @Test
    void acceptsCompleteHtmlDocument() {
        assertTrue(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<!DOCTYPE html><html lang='uz'><head>"
            + "<meta charset='UTF-8'>"
            + "<meta name='viewport' "
            + "content='width=device-width, initial-scale=1'>"
            + "<title>Banner</title>"
            + "<style>body{margin:0}</style>"
            + "</head><body><div>Oson Market</div>"
            + "</body></html>"
        ));
    }

    @Test
    void acceptsHtmlWithSafeGradient() {
        assertTrue(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<style>.banner{background:"
            + "linear-gradient(90deg,green,blue)}</style>"
            + "<div class='banner'>Oson Market</div>"
        ));
    }

    @Test
    void acceptsHtmlWithSafeAnimation() {
        assertTrue(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<style>@keyframes fade{from{opacity:0}"
            + "to{opacity:1}}"
            + ".banner{animation:fade 1s ease}</style>"
            + "<div class='banner'>Banner</div>"
        ));
    }

    @Test
    void acceptsHtmlWithSafeInlineStyle() {
        assertTrue(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<div style='color:white;background:green'>"
            + "Banner</div>"
        ));
    }

    @Test
    void acceptsHtmlWithResponsiveCss() {
        assertTrue(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<style>@media(max-width:600px){"
            + ".banner{padding:10px}}</style>"
            + "<div class='banner'>Banner</div>"
        ));
    }

    @Test
    void rejectsHtmlWithExternalCssResource() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<style>.banner{background:"
            + "url(https://example.com/a.png)}</style>"
            + "<div class='banner'>Banner</div>"
        ));
    }

    @Test
    void rejectsHtmlWithInlineExternalResource() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<div style='background:"
            + "url(https://example.com/a.png)'>Banner</div>"
        ));
    }

    @Test
    void rejectsHtmlWithCssImport() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<style>@import 'https://example.com/a.css';"
            + "</style><div>Banner</div>"
        ));
    }

    @Test
    void rejectsHtmlWithEncodedInlineUrl() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<div style='background:&#117;rl(/api/private)'>"
            + "Banner</div>"
        ));
    }

    @Test
    void rejectsHtmlWithNestedUnsafeCss() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<style>@media(max-width:600px){"
            + ".banner{background:url(/api/private)}}"
            + "</style><div class='banner'>Banner</div>"
        ));
    }

    @Test
    void rejectsHtmlWithUnsafeCssFunction() {
        assertFalse(AdvertisementHtmlPolicy.hasAllowedStructure(
            "<div style='width:expression(alert(1))'>"
            + "Banner</div>"
        ));
    }

    @Test
    void normalizesCompleteHtml() {
        String result = AdvertisementHtmlPolicy.normalizeHtml(
            "<!DOCTYPE html><html lang='uz'><head>"
            + "<meta charset='UTF-8'>"
            + "<title>Banner</title>"
            + "</head><body><div>Oson Market</div>"
            + "</body></html>"
        );

        assertTrue(result.contains("Oson Market"));
        assertTrue(result.contains("lang=\"uz\""));
        assertFalse(result.contains("<meta"));
        assertTrue(
            AdvertisementHtmlPolicy.hasAllowedStructure(result)
        );
    }

    @Test
    void removesHtmlComments() {
        String result = AdvertisementHtmlPolicy.normalizeHtml(
            "<!-- comment --><div>Banner</div>"
        );

        assertFalse(result.contains("<!--"));
        assertTrue(result.contains("Banner"));
    }

    @Test
    void preservesSafeCss() {
        String result = AdvertisementHtmlPolicy.normalizeHtml(
            "<style>.banner{background:"
            + "linear-gradient(90deg,green,blue)}</style>"
            + "<div class='banner'>Banner</div>"
        );

        assertTrue(result.contains("linear-gradient"));
        assertTrue(
            AdvertisementHtmlPolicy.hasAllowedStructure(result)
        );
    }

    @Test
    void preservesRussianText() {
        String result = AdvertisementHtmlPolicy.normalizeHtml(
            "<div lang='ru'>Скидка 50%</div>"
        );

        assertTrue(result.contains("Скидка 50%"));
    }

    @Test
    void rejectsUnsafeHtmlDuringNormalization() {
        assertThrows(
            IllegalArgumentException.class,
            () -> AdvertisementHtmlPolicy.normalizeHtml(
                "<script>alert(1)</script>"
            )
        );
    }

    @Test
    void rejectsUnsafeCssDuringNormalization() {
        assertThrows(
            IllegalArgumentException.class,
            () -> AdvertisementHtmlPolicy.normalizeHtml(
                "<div style='background:url(/api/private)'>"
                + "Banner</div>"
            )
        );
    }

    @Test
    void rejectsMetaRedirectDuringNormalization() {
        assertThrows(
            IllegalArgumentException.class,
            () -> AdvertisementHtmlPolicy.normalizeHtml(
                "<meta http-equiv='refresh' "
                + "content='0;url=https://example.com'>"
            )
        );
    }

    @Test
    void normalizationIsStable() {
        String first = AdvertisementHtmlPolicy.normalizeHtml(
            "<div class='banner'>Oson Market</div>"
        );

        String second =
            AdvertisementHtmlPolicy.normalizeHtml(first);

        assertEquals(first, second);
    }

    @Test
    void acceptsBannerViewportAndAccessibility() {
        String html = """
            <!DOCTYPE html>
            <html lang="uz">
            <head>
            <meta charset="UTF-8">
            <meta name="viewport"
                  content="width=device-width, initial-scale=1.0">
            <title>OSON MARKET</title>
            </head>
            <body>
            <section class="om-banner">
                <div aria-hidden="true">OSON MARKET</div>
            </section>
            </body>
            </html>
            """;

        org.junit.jupiter.api.Assertions.assertTrue(
            AdvertisementHtmlPolicy.hasAllowedStructure(html)
        );

        org.junit.jupiter.api.Assertions.assertNotNull(
            AdvertisementHtmlPolicy.normalizeHtml(html)
        );
    }

    @Test
    void acceptsModernResponsiveBannerCss() {
        String html = """
            <style>
            .om-banner {
                width: 100%;
                aspect-ratio: 16 / 5;
                container-type: inline-size;
                isolation: isolate;
                background: linear-gradient(
                    115deg, #fffdf5, #83b947
                );
            }
            .om-logo {
                font-size: 5.1cqw;
                letter-spacing: -0.18cqw;
                border-radius: 0.9cqw;
                box-shadow: 0 0.7cqw 1.5cqw #24501e22;
                transform: rotate(-6deg);
            }
            .om-logo::before {
                content: "";
                position: absolute;
            }
            </style>
            <section class="om-banner">
                <div class="om-logo">OSON MARKET</div>
            </section>
            """;

        org.junit.jupiter.api.Assertions.assertTrue(
            AdvertisementHtmlPolicy.hasAllowedStructure(html)
        );
    }

    @Test
    void bannerCompatibilityDoesNotAllowScripts() {
        org.junit.jupiter.api.Assertions.assertFalse(
            AdvertisementHtmlPolicy.hasAllowedStructure(
                "<div aria-hidden='true'>Banner</div>"
                + "<script>alert(1)</script>"
            )
        );
    }

    @Test
    void bannerCompatibilityDoesNotAllowExternalResources() {
        org.junit.jupiter.api.Assertions.assertFalse(
            AdvertisementHtmlPolicy.hasAllowedStructure(
                "<style>div{background:"
                + "url(https://example.com/image.png)}"
                + "</style><div>Banner</div>"
            )
        );
    }
}
