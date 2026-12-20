package uz.osonmarket.advertising.admin;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdvertisementCssPolicyTest {

    @Test
    void acceptsBasicStyles() {
        assertTrue(AdvertisementCssPolicy.allowsStylesheet(
            ".banner{color:white;background:green;"
            + "border-radius:20px;padding:16px}"
        ));
    }

    @Test
    void acceptsGradient() {
        assertTrue(AdvertisementCssPolicy.allowsStylesheet(
            ".banner{background:linear-gradient(90deg,green,blue)}"
        ));
    }

    @Test
    void acceptsFlexbox() {
        assertTrue(AdvertisementCssPolicy.allowsStylesheet(
            ".banner{display:flex;align-items:center;"
            + "justify-content:space-between}"
        ));
    }

    @Test
    void acceptsGrid() {
        assertTrue(AdvertisementCssPolicy.allowsStylesheet(
            ".banner{display:grid;grid-template-columns:1fr 1fr}"
        ));
    }

    @Test
    void acceptsAnimation() {
        assertTrue(AdvertisementCssPolicy.allowsStylesheet(
            "@keyframes fade{from{opacity:0}to{opacity:1}}"
            + ".banner{animation:fade 1s ease}"
        ));
    }

    @Test
    void acceptsMediaQuery() {
        assertTrue(AdvertisementCssPolicy.allowsStylesheet(
            "@media(max-width:600px){.banner{padding:10px}}"
        ));
    }

    @Test
    void acceptsInlineStyle() {
        assertTrue(AdvertisementCssPolicy.allowsInlineStyle(
            "color:white;background:green"
        ));
    }

    @Test
    void rejectsExternalUrl() {
        assertFalse(AdvertisementCssPolicy.allowsStylesheet(
            ".banner{background:url(https://example.com/a.png)}"
        ));
    }

    @Test
    void rejectsRelativeUrl() {
        assertFalse(AdvertisementCssPolicy.allowsInlineStyle(
            "background:url(/api/private)"
        ));
    }

    @Test
    void rejectsDataUrl() {
        assertFalse(AdvertisementCssPolicy.allowsInlineStyle(
            "background:url(data:image/png;base64,AAAA)"
        ));
    }

    @Test
    void rejectsImport() {
        assertFalse(AdvertisementCssPolicy.allowsStylesheet(
            "@import 'https://example.com/a.css';"
        ));
    }

    @Test
    void rejectsFontFace() {
        assertFalse(AdvertisementCssPolicy.allowsStylesheet(
            "@font-face{font-family:test;src:url(test.woff)}"
        ));
    }

    @Test
    void rejectsExpression() {
        assertFalse(AdvertisementCssPolicy.allowsInlineStyle(
            "width:expression(alert(1))"
        ));
    }

    @Test
    void rejectsEscapedSyntax() {
        assertFalse(AdvertisementCssPolicy.allowsInlineStyle(
            "background:u\\72l(https://example.com)"
        ));
    }

    @Test
    void rejectsNestedExternalUrl() {
        assertFalse(AdvertisementCssPolicy.allowsStylesheet(
            "@media(max-width:600px){"
            + ".banner{background:url(https://example.com)}}"
        ));
    }

    @Test
    void rejectsImageSet() {
        assertFalse(AdvertisementCssPolicy.allowsInlineStyle(
            "background-image:image-set('https://example.com/a.png' 1x)"
        ));
    }

    @Test
    void rejectsOversizedCss() {
        assertFalse(AdvertisementCssPolicy.allowsStylesheet(
            "a".repeat(65537)
        ));
    }

    @Test
    void rejectsNull() {
        assertFalse(AdvertisementCssPolicy.allowsStylesheet(null));
    }

    @Test
    void rejectsHtmlBreakout() {
        assertFalse(AdvertisementCssPolicy.allowsStylesheet(
            "</style><script>alert(1)</script>"
        ));
    }
}