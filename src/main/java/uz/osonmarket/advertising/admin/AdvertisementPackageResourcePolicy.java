package uz.osonmarket.advertising.admin;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

final class AdvertisementPackageResourcePolicy {

    private static final Set<String> TAGS = Set.of(
        "html", "head", "body", "title", "meta",
        "style", "link", "script",
        "div", "span", "section", "article",
        "header", "footer", "main",
        "h1", "h2", "h3", "h4", "h5", "h6",
        "p", "strong", "b", "em", "i", "small",
        "br", "hr", "ul", "ol", "li",
        "figure", "figcaption", "blockquote",
        "img", "video", "source", "button", "input", "label", "details", "summary", "a"
    );

    private static final Set<String> COMMON = Set.of(
        "class", "id", "style", "title",
        "lang", "dir", "role",
        "aria-label", "aria-hidden"
    );

    private static final Set<String> IMAGES = Set.of(
        "png", "jpg", "jpeg"
    );

    private AdvertisementPackageResourcePolicy() {}

    static void validateArchive(byte[] archive) {

        Map<String, byte[]> files =
            AdvertisementPackageReader.read(archive);

        for (var file : files.entrySet()) {
            AdvertisementPackageFilePolicy.validateFile(
                file.getKey(), file.getValue()
            );
        }

        validateResources(files);
    }

    static void validateResources(
            Map<String, byte[]> files) {

        if (files == null
                || !files.containsKey("index.html")) {
            throw invalid();
        }

        for (var file : files.entrySet()) {

            String extension = extension(file.getKey());

            if ("html".equals(extension)
                    && !"index.html".equals(file.getKey())) {
                throw diagnostic(
                    file.getKey(), "ADDITIONAL_HTML", ""
                );
            }

            if ("css".equals(extension)) {
                boolean allowed;

                try {
                    allowed = AdvertisementCssPolicy.allowsStylesheet(
                        AdvertisementPackageCssComments.normalize(
                            text(file.getValue())
                        ), path -> localImage(files, path)
                    );
                } catch (IllegalArgumentException ex) {
                    allowed = false;
                }

                if (!allowed) {
                    throw diagnostic(
                        file.getKey(), "INVALID_CSS", ""
                    );
                }
            }
        }

        var document = Jsoup.parse(
            text(files.get("index.html"))
        );

        if (document.getAllElements().size() > 2000) {
            throw invalid();
        }

        for (Element element : document.getAllElements()) {

            if (element == document) {
                continue;
            }

            String tag = element.normalName();

            if (!TAGS.contains(tag)) {
                throw diagnostic(
                    "index.html", "FORBIDDEN_TAG", tag
                );
            }

            if ("meta".equals(tag)) {
                validateMeta(element);
                continue;
            }

            for (var attribute : element.attributes()) {

                String key = attribute.getKey();

                if (!COMMON.contains(key)
                        && !allowedAttribute(tag, key)) {
                    throw diagnostic(
                        "index.html", "FORBIDDEN_ATTRIBUTE",
                        tag + ":" + key
                    );
                }
            }

            if (element.hasAttr("style")
                    && !AdvertisementCssPolicy.allowsInlineStyle(
                        AdvertisementPackageCssComments.normalize(element.attr("style")), path -> localImage(files, path))) {
                throw invalid();
            }

            switch (tag) {

                case "a" -> {
                    String anchorHref = element.attr("href");

                    if (isLocalImageAnchor(anchorHref)) {
                        requireFile(files, anchorHref, IMAGES);
                    } else {
                        validateAnchor(anchorHref);
                    }

                    if (element.hasAttr("target")
                            && !"_blank".equals(element.attr("target"))
                            && !"_self".equals(element.attr("target"))) {
                        throw invalid();
                    }
                }

                case "input" -> {
                    if (!Set.of("checkbox", "radio").contains(
                            element.attr("type").toLowerCase(Locale.ROOT))) {
                        throw invalid();
                    }
                }

                case "button" -> {
                    if (!"button".equalsIgnoreCase(
                            element.attr("type"))) {
                        throw invalid();
                    }
                }

                case "style" -> {
                    if (!AdvertisementCssPolicy.allowsStylesheet(
                            AdvertisementPackageCssComments.normalize(element.data()), path -> localImage(files, path))) {
                        throw invalid();
                    }
                }

                case "link" -> {
                    if (!"stylesheet".equalsIgnoreCase(
                            element.attr("rel"))) {
                        throw invalid();
                    }

                    requireFile(
                        files,
                        element.attr("href"),
                        Set.of("css")
                    );
                }

                case "script" -> {
                    if (!element.data().isBlank()) {
                        throw invalid();
                    }

                    requireFile(
                        files,
                        element.attr("src"),
                        Set.of("js")
                    );
                }

                case "img" -> requireFile(
                    files,
                    element.attr("src"),
                    IMAGES
                );

                case "video" -> {

                    if (element.hasAttr("src")) {
                        requireFile(
                            files,
                            element.attr("src"),
                            Set.of("mp4")
                        );
                    } else if (element.children().stream()
                            .noneMatch(child ->
                                "source".equals(
                                    child.normalName()))) {
                        throw invalid();
                    }

                    if (element.hasAttr("poster")) {
                        requireFile(
                            files,
                            element.attr("poster"),
                            IMAGES
                        );
                    }
                }

                case "source" -> {

                    if (element.parent() == null
                            || !"video".equals(
                                element.parent().normalName())) {
                        throw invalid();
                    }

                    requireFile(
                        files,
                        element.attr("src"),
                        Set.of("mp4")
                    );

                    if (element.hasAttr("type")
                            && !"video/mp4".equalsIgnoreCase(
                                element.attr("type"))) {
                        throw invalid();
                    }
                }

                default -> {}
            }
        }
    }

    private static boolean allowedAttribute(
            String tag, String key) {

        return switch (tag) {
            case "a" ->
                Set.of("href", "target", "rel").contains(key);

            case "input" ->
                Set.of("type", "name", "value", "checked", "disabled").contains(key);

            case "label" ->
                "for".equals(key);

            case "details" ->
                "open".equals(key);

            case "button" ->
                Set.of("type", "disabled").contains(key);

            case "link" ->
                Set.of("rel", "href").contains(key);

            case "script" ->
                Set.of("src", "defer").contains(key);

            case "img" ->
                Set.of("src", "alt", "width", "height")
                    .contains(key);

            case "video" ->
                Set.of(
                    "src", "poster", "width", "height",
                    "autoplay", "muted", "loop",
                    "playsinline", "controls", "preload"
                ).contains(key);

            case "source" ->
                Set.of("src", "type").contains(key);

            default -> false;
        };
    }

    static void validateAnchor(String href) {
        if (href == null || href.isBlank()
                || href.length() > 2048
                || href.codePoints().anyMatch(c ->
                    Character.isISOControl(c)
                    || Character.isWhitespace(c))) {
            throw invalid();
        }

        if (href.matches("#[A-Za-z0-9_-]+")) {
            return;
        }

        try {
            java.net.URI uri = java.net.URI.create(href);

            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || uri.getHost() == null
                    || uri.getUserInfo() != null
                    || href.contains("\\")) {
                throw invalid();
            }
        } catch (IllegalArgumentException ex) {
            throw invalid();
        }
    }

    private static void validateMeta(Element element) {

        if (element.attributes().size() == 1
                && element.hasAttr("charset")
                && "UTF-8".equalsIgnoreCase(
                    element.attr("charset"))) {
            return;
        }

        if (element.attributes().size() == 2
                && "viewport".equalsIgnoreCase(
                    element.attr("name"))) {

            String content = element.attr("content")
                .replace(" ", "");

            if (Set.of(
                    "width=device-width,initial-scale=1",
                    "width=device-width,initial-scale=1.0"
                ).contains(content)) {
                return;
            }
        }

        throw invalid();
    }

    private static boolean localImage(
            Map<String, byte[]> files, String path) {
        try {
            requireFile(files, path, IMAGES);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static void requireFile(
            Map<String, byte[]> files,
            String path,
            Set<String> extensions) {

        if (path == null
                || path.isBlank()
                || path.length() > 240
                || !path.matches(
                    "[A-Za-z0-9_-][A-Za-z0-9._/-]*")) {
            throw invalid();
        }

        for (String part : path.split("/", -1)) {

            if (!part.matches(
                    "[A-Za-z0-9_-][A-Za-z0-9._-]{0,99}")
                    || part.endsWith(".")) {
                throw invalid();
            }
        }

        if (!files.containsKey(path)) {
            throw diagnostic(
                "index.html", "MISSING_RESOURCE", path
            );
        }

        if (!extensions.contains(extension(path))) {
            throw diagnostic(
                "index.html", "INVALID_RESOURCE_TYPE", path
            );
        }
    }

    private static String extension(String path) {

        int dot = path.lastIndexOf('.');

        return dot < 0 ? "" :
            path.substring(dot + 1)
                .toLowerCase(Locale.ROOT);
    }

    private static String text(byte[] bytes) {
        return new String(
            bytes, StandardCharsets.UTF_8
        );
    }

    static final class Diagnostic
            extends IllegalArgumentException {

        private final java.util.List<String> fields;

        Diagnostic(String file, String reason, String detail) {
            super("Invalid advertisement package resource");

            fields = java.util.List.of(
                "file=" + safe(file),
                "reason=" + safe(reason),
                "detail=" + safe(detail)
            );
        }

        java.util.List<String> fields() {
            return fields;
        }

        private static String safe(String value) {
            if (value == null) {
                return "";
            }

            String cleaned = value.replaceAll(
                "[^A-Za-z0-9._/:-]", "_"
            );

            return cleaned.substring(
                0, Math.min(cleaned.length(), 240)
            );
        }
    }

    private static Diagnostic diagnostic(
            String file, String reason, String detail) {
        return new Diagnostic(file, reason, detail);
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException(
            "Invalid advertisement package resource"
        );
    }

    static boolean isLocalImageAnchor(String href) {
        return href != null
            && href.length() <= 240
            && href.matches(
                "[A-Za-z0-9_-][A-Za-z0-9._/-]*"
            )
            && java.util.Arrays.stream(href.split("/", -1))
                .allMatch(part ->
                    part.matches("[A-Za-z0-9_-][A-Za-z0-9._-]{0,99}")
                    && !part.endsWith("."))
            && IMAGES.contains(extension(href));
    }
}