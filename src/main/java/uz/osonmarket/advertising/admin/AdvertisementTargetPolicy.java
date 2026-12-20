package uz.osonmarket.advertising.admin;

import java.net.URI;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import uz.osonmarket.auth.api.AuthException;

final class AdvertisementTargetPolicy {

    private AdvertisementTargetPolicy() {}

    static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String url = value.strip();

        if (url.length() > 2048
                || url.contains("\\")
                || url.codePoints().anyMatch(c ->
                    Character.isISOControl(c)
                    || Character.isWhitespace(c))) {
            throw invalid();
        }

        URI uri;

        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException ex) {
            throw invalid();
        }

        if (url.startsWith("/")) {
            if (url.startsWith("//")) {
                throw invalid();
            }

            return internal(url);
        }

        if (!"https".equalsIgnoreCase(uri.getScheme())
                || uri.getHost() == null
                || uri.getRawUserInfo() != null
                || (uri.getPort() != -1
                    && uri.getPort() != 443)) {
            throw invalid();
        }

        String host = uri.getHost()
            .toLowerCase(Locale.ROOT);

        if (host.equals("osonmarket24.uz")
                || host.equals("www.osonmarket24.uz")) {

            String path = uri.getRawPath();

            if (path == null || path.isEmpty()) {
                path = "/";
            }

            if (uri.getRawQuery() != null) {
                path += "?" + uri.getRawQuery();
            }

            if (uri.getRawFragment() != null) {
                throw invalid();
            }

            return internal(path);
        }

        if (!host.matches(
                "[a-z0-9-]+(\\.[a-z0-9-]+)+")
                || host.matches("[0-9.]+")
                || host.endsWith(".localhost")
                || host.endsWith(".local")
                || host.endsWith(".internal")
                || host.endsWith(".osonmarket24.uz")
                || host.endsWith(".trycloudflare.com")) {
            throw invalid();
        }

        return uri.toASCIIString();
    }

    private static String internal(String path) {
        if (path.equals("/")
                || path.equals("/catalog")
                || path.equals("/about")
                || path.equals("/branches")
                || path.matches(
                    "/products/[A-Za-z0-9_-]{1,200}")
                || path.matches(
                    "/catalog\\?category=[A-Za-z0-9_-]{1,200}")) {
            return path;
        }

        throw invalid();
    }

    private static AuthException invalid() {
        return new AuthException(
            HttpStatus.BAD_REQUEST,
            "advertisement.invalidTarget"
        );
    }
}