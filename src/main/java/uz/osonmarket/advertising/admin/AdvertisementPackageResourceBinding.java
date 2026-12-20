package uz.osonmarket.advertising.admin;

import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

final class AdvertisementPackageResourceBinding {

    private static final long MAX_BINARY_BYTES =
        30L * 1024 * 1024;

    private static final Set<String> MEDIA_TYPES =
        Set.of(
            "image/png",
            "image/jpeg",
            "video/mp4"
        );

    private final Map<String,
        AdvertisementPackagePreparationService.PreviewResource>
        resources;

    private final Map<String, String> encoded =
        new HashMap<>();

    private long encodedCharacters;

    AdvertisementPackageResourceBinding(
            AdvertisementPackagePreparationService
                .PreviewPackage preview) {

        Objects.requireNonNull(preview);

        resources = Map.copyOf(
            preview.resources()
        );

        long total = 0;

        for (var entry : resources.entrySet()) {

            var resource = entry.getValue();

            if (!entry.getKey().equals(resource.path())) {
                throw invalid();
            }

            if (MEDIA_TYPES.contains(
                    resource.contentType())) {

                total += resource.content().length;

                if (total > MAX_BINARY_BYTES) {
                    throw invalid();
                }

            } else if (!"text/css".equals(resource.contentType())) {

                throw invalid();
            }
        }
    }

    String image(String path) {

        return media(
            path,
            Set.of("image/png", "image/jpeg")
        );
    }

    String video(String path) {

        return media(
            path,
            Set.of("video/mp4")
        );
    }

    boolean hasImage(String path) {

        if (!validPath(path)) {
            return false;
        }

        var resource = resources.get(path);

        return resource != null
            && Set.of(
                "image/png",
                "image/jpeg"
            ).contains(resource.contentType());
    }

    String javascript(String path) {
        var resource = require(
            path,
            Set.of("application/javascript", "text/javascript")
        );

        byte[] content = resource.content();

        if (content.length > 1024 * 1024) {
            throw invalid();
        }

        return "data:text/javascript;base64,"
            + Base64.getEncoder().encodeToString(content);
    }

    String stylesheet(String path) {

        var resource = require(
            path,
            Set.of("text/css")
        );

        String css = new String(
            resource.content(),
            java.nio.charset.StandardCharsets.UTF_8
        );

        css = AdvertisementPackageCssComments
            .normalize(css);

        if (!AdvertisementCssPolicy.allowsStylesheet(
                css, this::hasImage)) {

            throw invalid();
        }

        return css;
    }

    private String media(
            String path,
            Set<String> allowedTypes) {

        var resource = require(
            path,
            allowedTypes
        );

        String existing = encoded.get(path);

        if (existing != null) {
            return existing;
        }

        byte[] content = resource.content();

        long expectedLength =
            4L * ((content.length + 2L) / 3L)
            + resource.contentType().length()
            + 13L;

        if (encodedCharacters + expectedLength
                > 41L * 1024 * 1024) {
            throw invalid();
        }

        String result =
            "data:"
            + resource.contentType()
            + ";base64,"
            + Base64.getEncoder()
                .encodeToString(content);

        encodedCharacters += result.length();

        encoded.put(path, result);

        return result;
    }

    private AdvertisementPackagePreparationService
            .PreviewResource require(
                String path,
                Set<String> allowedTypes) {

        if (!validPath(path)) {
            throw invalid();
        }

        var resource = resources.get(path);

        if (resource == null
                || !allowedTypes.contains(
                    resource.contentType())) {
            throw invalid();
        }

        return resource;
    }

    private static boolean validPath(String path) {

        if (path == null
                || path.isBlank()
                || path.length() > 240
                || !path.matches(
                    "[A-Za-z0-9_-][A-Za-z0-9._/-]*")) {

            return false;
        }

        for (String part : path.split("/", -1)) {

            if (!part.matches(
                    "[A-Za-z0-9_-][A-Za-z0-9._-]{0,99}")
                    || part.endsWith(".")) {

                return false;
            }
        }

        return true;
    }

    private static IllegalArgumentException invalid() {

        return new IllegalArgumentException(
            "Invalid advertisement resource binding"
        );
    }
}