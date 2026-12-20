package uz.osonmarket.advertising.admin;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdvertisementPackageCssBindingTest {

    private static final String PNG =
        "data:image/png;base64,YWJj";

    private static final String JPEG =
        "data:image/jpeg;base64,ZGVm";

    private AdvertisementPackageResourceBinding resources;
    private AdvertisementPackageCssBinding binding;

    @BeforeEach
    void setup() {

        resources = mock(
            AdvertisementPackageResourceBinding.class
        );

        when(resources.hasImage("banner.png"))
            .thenReturn(true);

        when(resources.hasImage("logo.jpg"))
            .thenReturn(true);

        when(resources.image("banner.png"))
            .thenReturn(PNG);

        when(resources.image("logo.jpg"))
            .thenReturn(JPEG);

        binding = new AdvertisementPackageCssBinding(
            resources
        );
    }

    @Test
    void bindsLocalBackground() {

        String result = binding.bindStylesheet(
            ".banner{background:url(banner.png)}"
        );

        assertTrue(result.contains(PNG));
        assertFalse(result.contains("banner.png"));
    }

    @Test
    void bindsQuotedImage() {

        String result = binding.bindStylesheet(
            ".banner{background-image:url('banner.png')}"
        );

        assertTrue(result.contains(PNG));
    }

    @Test
    void bindsMultipleImages() {

        String result = binding.bindStylesheet(
            ".banner{background-image:"
            + "url(banner.png),url(logo.jpg)}"
        );

        assertTrue(result.contains(PNG));
        assertTrue(result.contains(JPEG));
    }

    @Test
    void bindsInlineStyle() {

        String result = binding.bindInlineStyle(
            "background:url(banner.png);color:green"
        );

        assertTrue(result.contains(PNG));
        assertTrue(result.contains("green"));
    }

    @Test
    void bindsStylesheetFile() {

        when(resources.stylesheet("style.css"))
            .thenReturn(
                ".banner{background:url(banner.png)}"
            );

        assertTrue(
            binding.stylesheet("style.css")
                .contains(PNG)
        );
    }

    @Test
    void bindsMediaQuery() {

        String result = binding.bindStylesheet(
            "@media(max-width:600px){"
            + ".banner{background:url(banner.png)}}"
        );

        assertTrue(result.contains("@media"));
        assertTrue(result.contains(PNG));
    }

    @Test
    void preservesOrdinaryStyles() {

        String result = binding.bindStylesheet(
            ".banner{color:green;padding:12px}"
        );

        assertTrue(result.contains("green"));
        assertTrue(result.contains("12px"));

        verifyNoInteractions(resources);
    }

    @Test
    void supportsComments() {

        String result = binding.bindStylesheet(
            "/* Banner */"
            + ".banner{background:url(banner.png)}"
        );

        assertTrue(result.contains(PNG));
    }

    @Test
    void rejectsMissingImage() {

        assertThrows(
            IllegalArgumentException.class,
            () -> binding.bindStylesheet(
                ".banner{background:url(missing.png)}"
            )
        );
    }

    @Test
    void rejectsExternalImage() {

        assertThrows(
            IllegalArgumentException.class,
            () -> binding.bindStylesheet(
                ".banner{background:url("
                + "https://example.com/image.png)}"
            )
        );
    }

    @Test
    void rejectsImport() {

        assertThrows(
            IllegalArgumentException.class,
            () -> binding.bindStylesheet(
                "@import url('style.css');"
            )
        );
    }

    @Test
    void rejectsVideoAsBackground() {

        assertThrows(
            IllegalArgumentException.class,
            () -> binding.bindStylesheet(
                ".banner{background:url(video.mp4)}"
            )
        );
    }

    @Test
    void rejectsUnsupportedUriProperty() {

        assertThrows(
            IllegalArgumentException.class,
            () -> binding.bindStylesheet(
                ".banner{cursor:url(banner.png),auto}"
            )
        );
    }

    @Test
    void rejectsUserSuppliedDataUri() {

        assertThrows(
            IllegalArgumentException.class,
            () -> binding.bindStylesheet(
                ".banner{background:url('"
                + PNG + "')}"
            )
        );
    }

    @Test
    void rejectsHtmlInjection() {

        assertThrows(
            IllegalArgumentException.class,
            () -> binding.bindStylesheet(
                "</style><script>alert(1)</script>"
            )
        );
    }

    @Test
    void rejectsOversizedOutput() {

        when(resources.image("banner.png"))
            .thenReturn(
                "data:image/png;base64,"
                + "A".repeat(16 * 1024 * 1024)
            );

        assertThrows(
            IllegalArgumentException.class,
            () -> binding.bindStylesheet(
                ".banner{background:url(banner.png)}"
            )
        );
    }

    @Test
    void acceptsEmptyStyles() {

        assertEquals(
            "", binding.bindStylesheet("")
        );

        assertEquals(
            "", binding.bindInlineStyle("")
        );
    }

    @Test
    void rejectsNullStyles() {

        assertThrows(
            IllegalArgumentException.class,
            () -> binding.bindStylesheet(null)
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> binding.bindInlineStyle(null)
        );
    }
}