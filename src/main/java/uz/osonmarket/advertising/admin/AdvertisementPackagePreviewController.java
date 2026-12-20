package uz.osonmarket.advertising.admin;

import java.io.IOException;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(
    "/api/admin/advertisements/{id}/packages/{locale}/preview"
)
public class AdvertisementPackagePreviewController {

    private final AdvertisementPackagePreparationService preparation;

    private final AdvertisementPackagePreviewGuard guard;

    private final ObjectMapper mapper;

    public AdvertisementPackagePreviewController(
            AdvertisementPackagePreparationService preparation,
            AdvertisementPackagePreviewGuard guard,
            ObjectMapper mapper) {

        this.preparation = preparation;
        this.guard = guard;
        this.mapper = mapper;
    }

    record PreviewResponse(
        UUID advertisementId,
        AdvertisementPackageId.LocaleSlot locale,
        String sha256,
        String html,
        boolean containsJavaScript,
        boolean javaScriptEnabled
    ) {}

    record ErrorResponse(
        String code
    ) {}

    @GetMapping(
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public void preview(
            @PathVariable("id") UUID id,
            @PathVariable("locale")
            AdvertisementPackageId.LocaleSlot locale,
            HttpServletResponse response)
            throws IOException {

        response.setContentType(
            MediaType.APPLICATION_JSON_VALUE
        );

        response.setCharacterEncoding("UTF-8");

        response.setHeader(
            "Cache-Control",
            "no-store, private"
        );

        response.setHeader(
            "X-Content-Type-Options",
            "nosniff"
        );

        response.setHeader(
            "Content-Security-Policy",
            "default-src 'none'; frame-ancestors 'none'"
        );

        response.setHeader(
            "Referrer-Policy",
            "no-referrer"
        );

        try {

            guard.execute(() -> {

                PreviewResponse result;

                try {

                    var prepared =
                        preparation.preparePreview(
                            id, locale
                        );

                    String html =
                        AdvertisementPackagePreviewDocument
                            .build(prepared);

                    result = new PreviewResponse(
                        id,
                        locale,
                        prepared.metadata().sha256(),
                        html,
                        prepared.metadata()
                            .containsJavaScript(),
                        false
                    );
                }
                catch (IllegalArgumentException error) {

                    writeError(
                        response,
                        422,
                        "ADVERTISEMENT_PREVIEW_INVALID"
                    );

                    return null;
                }

                response.setStatus(200);

                try {

                    mapper.writeValue(
                        response.getOutputStream(),
                        result
                    );

                    response.flushBuffer();
                }
                catch (IOException error) {

                    throw new PreviewWriteException(
                        error
                    );
                }

                return null;
            });
        }
        catch (
            AdvertisementPackagePreviewGuard
                .PreviewBusyException error
        ) {

            response.setHeader(
                "Retry-After", "3"
            );

            writeError(
                response,
                429,
                "ADVERTISEMENT_PREVIEW_BUSY"
            );
        }
        catch (PreviewWriteException error) {

            throw error.ioException;
        }
    }

    private void writeError(
            HttpServletResponse response,
            int status,
            String code) {

        if (response.isCommitted()) {
            return;
        }

        response.setStatus(status);

        try {

            mapper.writeValue(
                response.getOutputStream(),
                new ErrorResponse(code)
            );
        }
        catch (IOException error) {

            throw new PreviewWriteException(
                error
            );
        }
    }

    private static final class PreviewWriteException
            extends RuntimeException {

        private final IOException ioException;

        private PreviewWriteException(
                IOException error) {

            super(error);

            this.ioException = error;
        }
    }
}