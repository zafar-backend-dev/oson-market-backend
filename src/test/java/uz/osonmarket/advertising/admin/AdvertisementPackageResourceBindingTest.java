package uz.osonmarket.advertising.admin;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdvertisementPackageResourceBindingTest {

    private byte[] text(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private AdvertisementPackagePreparationService.PreviewResource
            resource(String path, String type, byte[] content) {

        return new AdvertisementPackagePreparationService
            .PreviewResource(path, type, content);
    }

    private AdvertisementPackageResourceBinding binding(
            Map<String, AdvertisementPackagePreparationService
                .PreviewResource> resources) {

        var metadata =
            new AdvertisementPackagePreparationService
                .PreparedPackage(
                    UUID.randomUUID(),
                    AdvertisementPackageId.LocaleSlot.UNIVERSAL,
                    "0".repeat(64),
                    "<div>Preview</div>",
                    List.of(),
                    0,
                    false
                );

        return new AdvertisementPackageResourceBinding(
            new AdvertisementPackagePreparationService
                .PreviewPackage(metadata, resources)
        );
    }

    private AdvertisementPackageResourceBinding sample() {

        return binding(Map.of(
            "banner.png",
            resource(
                "banner.png",
                "image/png",
                new byte[]{1, 2, 3}
            ),
            "banner.jpg",
            resource(
                "banner.jpg",
                "image/jpeg",
                new byte[]{4, 5, 6}
            ),
            "banner.mp4",
            resource(
                "banner.mp4",
                "video/mp4",
                new byte[]{7, 8, 9}
            ),
            "style.css",
            resource(
                "style.css",
                "text/css",
                text("body { color: green; }")
            )
        ));
    }

    @Test
    void bindsPng() {

        assertEquals(
            "data:image/png;base64,AQID",
            sample().image("banner.png")
        );
    }

    @Test
    void bindsJpeg() {

        assertEquals(
            "data:image/jpeg;base64,BAUG",
            sample().image("banner.jpg")
        );
    }

    @Test
    void bindsMp4() {

        assertEquals(
            "data:video/mp4;base64,BwgJ",
            sample().video("banner.mp4")
        );
    }

    @Test
    void preservesBinaryContent() {

        String uri = sample().image("banner.png");

        byte[] decoded = Base64.getDecoder()
            .decode(uri.substring(uri.indexOf(',') + 1));

        assertArrayEquals(
            new byte[]{1, 2, 3},
            decoded
        );
    }

    @Test
    void reusesEncodedResource() {

        var binding = sample();

        assertSame(
            binding.image("banner.png"),
            binding.image("banner.png")
        );
    }

    @Test
    void retrievesValidatedCss() {

        assertEquals(
            "body { color: green; }",
            sample().stylesheet("style.css")
        );
    }

    @Test
    void identifiesOnlyImageResources() {

        var binding = sample();

        assertTrue(binding.hasImage("banner.png"));
        assertTrue(binding.hasImage("banner.jpg"));
        assertFalse(binding.hasImage("banner.mp4"));
        assertFalse(binding.hasImage("style.css"));
        assertFalse(binding.hasImage("missing.png"));
    }

    @Test
    void rejectsExternalAndTraversalPaths() {

        var binding = sample();

        for (String path : List.of(
                "https://example.com/banner.png",
                "../banner.png",
                "/banner.png",
                "folder/../banner.png",
                "folder\\banner.png",
                "banner.png?x=1",
                "banner.png#x")) {

            assertThrows(
                IllegalArgumentException.class,
                () -> binding.image(path)
            );
        }
    }

    @Test
    void rejectsMissingAndIncorrectResourceTypes() {

        var binding = sample();

        assertThrows(
            IllegalArgumentException.class,
            () -> binding.image("missing.png")
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> binding.image("banner.mp4")
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> binding.video("banner.png")
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> binding.stylesheet("banner.png")
        );
    }

    @Test
    void rejectsJavaScriptResource() {

        assertThrows(
            IllegalArgumentException.class,
            () -> binding(Map.of(
                "script.js",
                resource(
                    "script.js",
                    "text/javascript",
                    text("const value = 1;")
                )
            ))
        );
    }

    @Test
    void rejectsExternalCssImage() {

        var binding = binding(Map.of(
            "style.css",
            resource(
                "style.css",
                "text/css",
                text("""
                    body {
                        background-image:
                            url("https://example.com/a.png");
                    }
                    """)
            )
        ));

        assertThrows(
            IllegalArgumentException.class,
            () -> binding.stylesheet("style.css")
        );
    }

    @Test
    void rejectsMismatchedResourceIdentity() {

        assertThrows(
            IllegalArgumentException.class,
            () -> binding(Map.of(
                "banner.png",
                resource(
                    "other.png",
                    "image/png",
                    new byte[]{1}
                )
            ))
        );
    }
}