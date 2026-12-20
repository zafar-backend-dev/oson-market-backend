package uz.osonmarket.advertising.admin;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdvertisementPackagePreviewControllerTest {

    private final UUID id = UUID.randomUUID();

    private final AdvertisementPackageId.LocaleSlot locale =
        AdvertisementPackageId.LocaleSlot.UNIVERSAL;

    private final String hash = "a".repeat(64);

    private AdvertisementPackagePreparationService preparation;

    private AdvertisementPackagePreviewGuard guard;

    private AdvertisementPackagePreviewController controller;

    private ObjectMapper mapper;

    @BeforeEach
    void setup() {

        preparation = mock(
            AdvertisementPackagePreparationService.class
        );

        guard = new AdvertisementPackagePreviewGuard();

        mapper = new ObjectMapper();

        controller =
            new AdvertisementPackagePreviewController(
                preparation, guard, mapper
            );

        when(preparation.preparePreview(id, locale))
            .thenReturn(prepared(false));
    }

    private AdvertisementPackagePreparationService.PreviewPackage
            prepared(boolean containsJavaScript) {

        var metadata =
            new AdvertisementPackagePreparationService
                .PreparedPackage(
                    id,
                    locale,
                    hash,
                    "<h1>Oson Market</h1>"
                    + "<script>alert(1)</script>",
                    List.of(),
                    0,
                    containsJavaScript
                );

        return new AdvertisementPackagePreparationService
            .PreviewPackage(metadata, Map.of());
    }

    private MockHttpServletResponse request()
            throws Exception {

        var response = new MockHttpServletResponse();

        controller.preview(id, locale, response);

        return response;
    }

    @Test
    void returnsSuccessfulPreview() throws Exception {

        var response = request();

        assertEquals(200, response.getStatus());

        var body = mapper.readTree(
            response.getContentAsString()
        );

        assertTrue(
            body.get("html").asText()
                .contains("Oson Market")
        );
    }

    @Test
    void returnsCorrectMetadata() throws Exception {

        var body = mapper.readTree(
            request().getContentAsString()
        );

        assertEquals(
            id.toString(),
            body.get("advertisementId").asText()
        );

        assertEquals(
            "UNIVERSAL",
            body.get("locale").asText()
        );

        assertEquals(
            hash,
            body.get("sha256").asText()
        );
    }

    @Test
    void returnsJsonNotHtml() throws Exception {

        var response = request();

        assertTrue(
            response.getContentType()
                .startsWith("application/json")
        );

        assertEquals(
            "UTF-8",
            response.getCharacterEncoding()
        );
    }

    @Test
    void disablesCaching() throws Exception {

        assertEquals(
            "no-store, private",
            request().getHeader("Cache-Control")
        );
    }

    @Test
    void addsSecurityHeaders() throws Exception {

        var response = request();

        assertEquals(
            "nosniff",
            response.getHeader(
                "X-Content-Type-Options"
            )
        );

        assertEquals(
            "no-referrer",
            response.getHeader("Referrer-Policy")
        );

        assertTrue(
            response.getHeader(
                "Content-Security-Policy"
            ).contains("default-src 'none'")
        );

        assertTrue(
            response.getHeader(
                "Content-Security-Policy"
            ).contains("frame-ancestors 'none'")
        );
    }

    @Test
    void reportsJavaScriptWithoutEnablingIt()
            throws Exception {

        when(preparation.preparePreview(id, locale))
            .thenReturn(prepared(true));

        var body = mapper.readTree(
            request().getContentAsString()
        );

        assertTrue(
            body.get("containsJavaScript").asBoolean()
        );

        assertFalse(
            body.get("javaScriptEnabled").asBoolean()
        );

        assertFalse(
            body.get("html").asText()
                .contains("<script")
        );

        assertFalse(
            body.get("html").asText()
                .contains("alert(1)")
        );
    }

    @Test
    void reportsNoJavaScript() throws Exception {

        var body = mapper.readTree(
            request().getContentAsString()
        );

        assertFalse(
            body.get("containsJavaScript").asBoolean()
        );

        assertFalse(
            body.get("javaScriptEnabled").asBoolean()
        );
    }

    @Test
    void rejectsInvalidPackage() throws Exception {

        when(preparation.preparePreview(id, locale))
            .thenThrow(
                new IllegalArgumentException(
                    "Internal validation details"
                )
            );

        var response = request();

        assertEquals(422, response.getStatus());

        var body = mapper.readTree(
            response.getContentAsString()
        );

        assertEquals(
            "ADVERTISEMENT_PREVIEW_INVALID",
            body.get("code").asText()
        );

        assertFalse(
            response.getContentAsString()
                .contains("Internal validation details")
        );
    }

    @Test
    void rejectsBusyRequest() {

        guard.execute(() -> {

            try {

                var response = request();

                assertEquals(
                    429,
                    response.getStatus()
                );

                assertEquals(
                    "3",
                    response.getHeader("Retry-After")
                );

                var body = mapper.readTree(
                    response.getContentAsString()
                );

                assertEquals(
                    "ADVERTISEMENT_PREVIEW_BUSY",
                    body.get("code").asText()
                );

                verifyNoInteractions(preparation);
            }
            catch (Exception error) {
                throw new AssertionError(error);
            }

            return null;
        });
    }

    @Test
    void recoversAfterBusyRequest() throws Exception {

        guard.execute(() -> {

            try {
                assertEquals(
                    429,
                    request().getStatus()
                );
            }
            catch (Exception error) {
                throw new AssertionError(error);
            }

            return null;
        });

        assertEquals(200, request().getStatus());
    }

    @Test
    void recoversAfterInvalidPackage()
            throws Exception {

        when(preparation.preparePreview(id, locale))
            .thenThrow(new IllegalArgumentException())
            .thenReturn(prepared(false));

        assertEquals(422, request().getStatus());
        assertEquals(200, request().getStatus());
    }

    @Test
    void doesNotCachePreviousPreview()
            throws Exception {

        request();
        request();

        verify(preparation, times(2))
            .preparePreview(id, locale);
    }
}