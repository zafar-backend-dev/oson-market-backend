package uz.osonmarket.advertising.admin;

import java.io.IOException;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonGenerator;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import uz.osonmarket.advertising.admin.AdvertisementModel.Channel;
import uz.osonmarket.advertising.admin.AdvertisementVisibilityPolicy.Placement;
import uz.osonmarket.advertising.admin.AdvertisementStorefrontService.Language;

@RestController
@RequestMapping("/api/site/advertisements")
public class AdvertisementPackageDeliveryController {

    private final AdvertisementPackageDeliveryService service;
    private final ObjectMapper mapper;

    public AdvertisementPackageDeliveryController(
            AdvertisementPackageDeliveryService service,
            ObjectMapper mapper) {

        this.service = service;
        this.mapper = mapper;
    }

    @GetMapping(
        path = "/{id}/package",
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public void content(
            @PathVariable("id") UUID id,
            @RequestParam("channel") Channel channel,
            @RequestParam("placement") Placement placement,
            @RequestParam(
                name = "language",
                defaultValue = "uz"
            ) Language language,
            @AuthenticationPrincipal Jwt jwt,
            HttpServletResponse response)
            throws IOException {

        response.setContentType(
            MediaType.APPLICATION_JSON_VALUE
        );

        response.setCharacterEncoding("UTF-8");

        response.setHeader(
            "Cache-Control", "no-store, private"
        );

        response.addHeader("Vary", "Authorization");

        response.setHeader(
            "X-Content-Type-Options", "nosniff"
        );

        response.setHeader(
            "Referrer-Policy", "no-referrer"
        );

        response.setHeader(
            "Content-Security-Policy",
            "default-src 'none'; frame-ancestors 'none'"
        );

        UUID userId = userId(jwt);

        if (jwt != null && userId == null) {
            response.setStatus(404);
            return;
        }

        try {

            boolean delivered = service.deliverProtected(
                id,
                channel,
                placement,
                language,
                userId,
                result -> {

                    response.setStatus(200);

                    mapper.writer()
                        .without(
                            JsonGenerator.Feature.AUTO_CLOSE_TARGET
                        )
                        .writeValue(
                            response.getOutputStream(),
                            result
                        );

                    response.flushBuffer();
                }
            );

            if (!delivered) {
                response.setStatus(404);
            }
        }
        catch (
            AdvertisementPackagePreviewGuard
                .PreviewBusyException error
        ) {

            if (response.isCommitted()) {
                throw error;
            }

            response.setStatus(429);
            response.setHeader("Retry-After", "3");
        }
    }

    private UUID userId(Jwt jwt) {

        if (jwt == null || jwt.getSubject() == null) {
            return null;
        }

        try {
            return UUID.fromString(jwt.getSubject());
        }
        catch (IllegalArgumentException error) {
            return null;
        }
    }
}