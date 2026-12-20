package uz.osonmarket.advertising.admin;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdvertisementPackageCssCommentsTest {

    private void validate(String css) {

        AdvertisementPackageResourcePolicy
            .validateResources(Map.of(
                "index.html",
                "<link rel='stylesheet' href='style.css'>"
                    .getBytes(StandardCharsets.UTF_8),
                "style.css",
                css.getBytes(StandardCharsets.UTF_8),
                "banner.png",
                new byte[]{1}
            ));
    }

    @Test
    void allowsNormalComment() {
        assertDoesNotThrow(() ->
            validate("/* Banner */ body{margin:0}"));
    }

    @Test
    void allowsMultilineComment() {
        assertDoesNotThrow(() ->
            validate("/* Banner\nDesign */ body{margin:0}"));
    }

    @Test
    void allowsMultipleComments() {
        assertDoesNotThrow(() ->
            validate("/* A */ body{/* B */color:red}"));
    }

    @Test
    void allowsLocalizedComment() {
        assertDoesNotThrow(() ->
            validate("/* Reklama dizayni */ body{color:red}"));
    }

    @Test
    void allowsLocalImageWithComment() {
        assertDoesNotThrow(() ->
            validate("/* Banner */ body{background:url(banner.png)}"));
    }

    @Test
    void allowsCommentInStyleElement() {
        assertDoesNotThrow(() ->
            AdvertisementPackageResourcePolicy
                .validateResources(Map.of(
                    "index.html",
                    "<style>/* Banner */ body{margin:0}</style>"
                        .getBytes(StandardCharsets.UTF_8)
                )));
    }

    @Test
    void allowsCommentInInlineStyle() {
        assertDoesNotThrow(() ->
            AdvertisementPackageResourcePolicy
                .validateResources(Map.of(
                    "index.html",
                    "<div style='/* Banner */ color:red'>Test</div>"
                        .getBytes(StandardCharsets.UTF_8)
                )));
    }

    @Test
    void rejectsUnclosedComment() {
        assertThrows(IllegalArgumentException.class,
            () -> validate("/* Unclosed"));
    }

    @Test
    void rejectsNestedComment() {
        assertThrows(IllegalArgumentException.class,
            () -> validate("/* A /* B */ body{margin:0}"));
    }

    @Test
    void rejectsExternalUrlAfterComment() {
        assertThrows(IllegalArgumentException.class,
            () -> validate(
                "/* A */ body{background:url(https://example.com/a.png)}"
            ));
    }

    @Test
    void rejectsImportAfterComment() {
        assertThrows(IllegalArgumentException.class,
            () -> validate("/* A */ @import 'style.css';"));
    }

    @Test
    void rejectsHtmlInsideComment() {
        assertThrows(IllegalArgumentException.class,
            () -> validate("/* </style> */ body{margin:0}"));
    }

    @Test
    void rejectsBackslash() {
        assertThrows(IllegalArgumentException.class,
            () -> validate("/* A */ body{color:\\72 ed}"));
    }

    @Test
    void rejectsUnmatchedCommentEnding() {
        assertThrows(IllegalArgumentException.class,
            () -> validate("*/ body{margin:0}"));
    }

    @Test
    void doesNotRemoveQuotedCommentMarkers() {
        assertEquals(
            "content:'/* text */'",
            AdvertisementPackageCssComments.normalize(
                "content:'/* text */'"
            )
        );
    }

    @Test
    void doesNotJoinSeparatedTokens() {
        assertEquals(
            "ex pression",
            AdvertisementPackageCssComments.normalize(
                "ex/**/pression"
            )
        );
    }

    @Test
    void standalonePolicyUnchanged() {
        assertFalse(
            AdvertisementCssPolicy.allowsStylesheet(
                "/* Banner */ body{margin:0}"
            )
        );
    }
}