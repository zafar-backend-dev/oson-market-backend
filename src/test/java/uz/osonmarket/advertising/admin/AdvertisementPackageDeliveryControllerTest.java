package uz.osonmarket.advertising.admin;

import java.io.IOException;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import uz.osonmarket.advertising.admin.AdvertisementModel.Channel;
import uz.osonmarket.advertising.admin.AdvertisementVisibilityPolicy.Placement;
import uz.osonmarket.advertising.admin.AdvertisementStorefrontService.Language;

class AdvertisementPackageDeliveryControllerTest {

    private final UUID id = UUID.randomUUID();
    private final UUID user = UUID.randomUUID();

    private final ObjectMapper mapper = new ObjectMapper();

    private AdvertisementPackageDeliveryService service;
    private AdvertisementPackageDeliveryController controller;

    @BeforeEach
    void setup() {

        service = mock(
            AdvertisementPackageDeliveryService.class
        );

        controller =
            new AdvertisementPackageDeliveryController(
                service, mapper
            );
    }

    private Jwt jwt(String subject) {

        Jwt jwt = mock(Jwt.class);

        when(jwt.getSubject()).thenReturn(subject);

        return jwt;
    }

    private MockHttpServletResponse request(
            Channel channel,
            Placement placement,
            Language language,
            Jwt jwt) throws IOException {

        var response = new MockHttpServletResponse();

        controller.content(
            id, channel, placement,
            language, jwt, response
        );

        return response;
    }

    private MockHttpServletResponse request(Jwt jwt)
            throws IOException {

        return request(
            Channel.WEB,
            Placement.HOME_BANNER,
            Language.uz,
            jwt
        );
    }

    private void reject(Jwt jwt) throws IOException {

        var response = request(jwt);

        assertEquals(404, response.getStatus());
        assertEquals(0, response.getContentAsByteArray().length);

        verifyNoInteractions(service);
    }

    private void successful(
            Channel channel,
            Language language) throws IOException {

        when(service.deliverProtected(
            eq(id),
            eq(channel),
            eq(Placement.HOME_BANNER),
            eq(language),
            eq(user),
            any()
        )).thenAnswer(invocation -> {

            AdvertisementPackageDeliveryService.ContentWriter writer =
                invocation.getArgument(5);

            writer.write(
                new AdvertisementPackageDeliveryService.Content(
                    id,
                    AdvertisementPackageId.LocaleSlot.UNIVERSAL,
                    "a".repeat(64),
                    "<html><body>Oson Market</body></html>",
                    false
                )
            );

            return true;
        });
    }

    @Test
    void anonymousRejected() throws Exception {
        reject(null);
    }

    @Test
    void missingSubjectRejected() throws Exception {
        reject(jwt(null));
    }

    @Test
    void emptySubjectRejected() throws Exception {
        reject(jwt(""));
    }

    @Test
    void invalidSubjectRejected() throws Exception {
        reject(jwt("invalid-user"));
    }

    @Test
    void unavailablePackageReturns404() throws Exception {

        var response = request(jwt(user.toString()));

        assertEquals(404, response.getStatus());
        assertEquals(0, response.getContentAsByteArray().length);

        verify(service).deliverProtected(
            eq(id),
            eq(Channel.WEB),
            eq(Placement.HOME_BANNER),
            eq(Language.uz),
            eq(user),
            any()
        );
    }

    @Test
    void androidRussianParametersForwarded()
            throws Exception {

        request(
            Channel.APP,
            Placement.PRODUCT_DETAIL,
            Language.ru,
            jwt(user.toString())
        );

        verify(service).deliverProtected(
            eq(id),
            eq(Channel.APP),
            eq(Placement.PRODUCT_DETAIL),
            eq(Language.ru),
            eq(user),
            any()
        );
    }

    @Test
    void allPlacementsForwarded() throws Exception {

        for (Placement placement : Placement.values()) {

            request(
                Channel.WEB,
                placement,
                Language.uz,
                jwt(user.toString())
            );

            verify(service).deliverProtected(
                eq(id),
                eq(Channel.WEB),
                eq(placement),
                eq(Language.uz),
                eq(user),
                any()
            );
        }
    }

    @Test
    void successfulDeliveryReturns200() throws Exception {

        successful(Channel.WEB, Language.uz);

        var response = request(jwt(user.toString()));

        assertEquals(200, response.getStatus());
        assertTrue(response.isCommitted());

        var json = mapper.readTree(
            response.getContentAsByteArray()
        );

        assertEquals(
            id.toString(),
            json.get("advertisementId").asText()
        );

        assertEquals(
            "UNIVERSAL",
            json.get("locale").asText()
        );

        assertEquals(
            "a".repeat(64),
            json.get("sha256").asText()
        );

        assertFalse(
            json.get("javaScriptEnabled").asBoolean()
        );

        assertTrue(
            json.get("html").asText()
                .contains("Oson Market")
        );
    }

    @Test
    void rejectedResponseCannotBeCached()
            throws Exception {

        var response = request(null);

        assertEquals(
            "no-store, private",
            response.getHeader("Cache-Control")
        );
    }

    @Test
    void successfulResponseCannotBeCached()
            throws Exception {

        successful(Channel.APP, Language.ru);

        var response = request(
            Channel.APP,
            Placement.HOME_BANNER,
            Language.ru,
            jwt(user.toString())
        );

        assertEquals(200, response.getStatus());

        assertEquals(
            "no-store, private",
            response.getHeader("Cache-Control")
        );
    }

    @Test
    void securityHeadersPresent() throws Exception {

        var response = request(null);

        assertEquals(
            "nosniff",
            response.getHeader("X-Content-Type-Options")
        );

        assertEquals(
            "no-referrer",
            response.getHeader("Referrer-Policy")
        );

        assertTrue(
            response.getHeaders("Vary")
                .contains("Authorization")
        );

        assertEquals(
            "default-src 'none'; frame-ancestors 'none'",
            response.getHeader("Content-Security-Policy")
        );
    }

    @Test
    void successfulResponseIsJson() throws Exception {

        successful(Channel.WEB, Language.uz);

        var response = request(jwt(user.toString()));

        assertTrue(
            response.getContentType()
                .startsWith("application/json")
        );

        assertEquals(
            "UTF-8",
            response.getCharacterEncoding()
        );

        assertEquals(
            "nosniff",
            response.getHeader("X-Content-Type-Options")
        );
    }

    @Test
    void busyReturns429WithRetryAfter()
            throws Exception {

        when(service.deliverProtected(
            eq(id),
            eq(Channel.WEB),
            eq(Placement.HOME_BANNER),
            eq(Language.uz),
            eq(user),
            any()
        )).thenThrow(
            new AdvertisementPackagePreviewGuard
                .PreviewBusyException()
        );

        var response = request(jwt(user.toString()));

        assertEquals(429, response.getStatus());

        assertEquals(
            "3", response.getHeader("Retry-After")
        );

        assertEquals(
            "no-store, private",
            response.getHeader("Cache-Control")
        );

        assertEquals(
            0, response.getContentAsByteArray().length
        );
    }

    @Test
    void responseFlushedBeforeProtectedOperationReturns()
            throws Exception {

        var response = new MockHttpServletResponse();

        when(service.deliverProtected(
            eq(id),
            eq(Channel.WEB),
            eq(Placement.HOME_BANNER),
            eq(Language.uz),
            eq(user),
            any()
        )).thenAnswer(invocation -> {

            AdvertisementPackageDeliveryService.ContentWriter writer =
                invocation.getArgument(5);

            assertFalse(response.isCommitted());

            writer.write(
                new AdvertisementPackageDeliveryService.Content(
                    id,
                    AdvertisementPackageId.LocaleSlot.UNIVERSAL,
                    "b".repeat(64),
                    "<html><body>Protected</body></html>",
                    false
                )
            );

            assertTrue(response.isCommitted());

            assertTrue(
                response.getContentAsByteArray().length > 0
            );

            return true;
        });

        controller.content(
            id,
            Channel.WEB,
            Placement.HOME_BANNER,
            Language.uz,
            jwt(user.toString()),
            response
        );

        assertEquals(200, response.getStatus());
    }
}