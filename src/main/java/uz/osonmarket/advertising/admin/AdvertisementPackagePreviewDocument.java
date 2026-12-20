package uz.osonmarket.advertising.admin;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Set;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.nodes.DataNode;
import org.jsoup.nodes.Comment;

final class AdvertisementPackagePreviewDocument {

    private static final long MAX_DOCUMENT =
        48L * 1024 * 1024;

    private static final String CSP =
        "default-src 'none'; "
        + "script-src 'none'; "
        + "style-src 'unsafe-inline'; "
        + "img-src data:; "
        + "media-src data:; "
        + "connect-src 'none'; "
        + "font-src 'none'; "
        + "object-src 'none'; "
        + "frame-src 'none'; "
        + "worker-src 'none'; "
        + "base-uri 'none'; "
        + "form-action 'none'";

    private static final Set<String> TAGS = Set.of(
        "div", "span", "section", "article",
        "header", "footer", "main",
        "h1", "h2", "h3", "h4", "h5", "h6",
        "p", "strong", "b", "em", "i", "small",
        "br", "hr", "ul", "ol", "li",
        "figure", "figcaption", "blockquote",
        "button", "img", "video", "source", "input", "label", "details", "summary", "a",
        "style", "link"
    );

    private static final Set<String> COMMON = Set.of(
        "class", "id", "title", "lang", "dir",
        "role", "aria-label", "aria-hidden"
    );

    static String build(
            AdvertisementPackagePreparationService
                .PreviewPackage preview) {

        return new AdvertisementPackagePreviewDocument()
            .render(preview);
    }

    private AdvertisementPackageResourceBinding resources;
    private AdvertisementPackageCssBinding css;
    private long budget;

    private String render(
            AdvertisementPackagePreparationService
                .PreviewPackage preview) {

        Objects.requireNonNull(preview);

        resources = new AdvertisementPackageResourceBinding(
            preview
        );

        css = new AdvertisementPackageCssBinding(
            resources
        );

        Document input = Jsoup.parse(
            preview.metadata().indexHtml()
        );

        Document output = Document.createShell("");

        output.outputSettings()
            .prettyPrint(false)
            .charset(StandardCharsets.UTF_8);

        output.head()
            .appendElement("meta")
            .attr("charset", "UTF-8");

        output.head()
            .appendElement("meta")
            .attr(
                "http-equiv",
                "Content-Security-Policy"
            )
            .attr("content", CSP);

        output.head()
            .appendElement("meta")
            .attr("name", "viewport")
            .attr(
                "content",
                "width=device-width,initial-scale=1"
            );

        copyAttributes(
            input.selectFirst("html"),
            output.selectFirst("html")
        );

        copyAttributes(
            input.body(),
            output.body()
        );

        for (Node node : input.head().childNodes()) {

            if (node instanceof Element element
                    && Set.of("style", "link", "script")
                        .contains(element.normalName())) {

                copy(node, output.head());
            }
        }

        for (Node node : input.body().childNodes()) {
            copy(node, output.body());
        }

        String result =
            "<!doctype html>" + output.outerHtml();

        if (result.getBytes(
                StandardCharsets.UTF_8
            ).length > MAX_DOCUMENT) {

            throw invalid();
        }

        return result;
    }

    private void copy(Node node, Element parent) {

        if (node instanceof Comment) {
            return;
        }

        if (node instanceof TextNode text) {

            String value = text.getWholeText();

            charge(value.length());

            parent.appendChild(
                new TextNode(value)
            );

            return;
        }

        if (!(node instanceof Element source)) {
            throw invalid();
        }

        String tag = source.normalName();

        if (tag.equals("script")) {
            return;
        }

        if (!TAGS.contains(tag)) {
            throw invalid();
        }

        charge(128);

        if (tag.equals("link")) {

            if (!"stylesheet".equalsIgnoreCase(
                    source.attr("rel"))) {

                throw invalid();
            }

            appendStyle(
                parent,
                css.stylesheet(source.attr("href"))
            );

            return;
        }

        if (tag.equals("style")) {

            appendStyle(
                parent,
                css.bindStylesheet(source.data())
            );

            return;
        }

        Element target = parent.appendElement(tag);

        copyAttributes(source, target);

        switch (tag) {

            case "img" -> {

                mediaAttribute(
                    target,
                    "src",
                    resources.image(source.attr("src"))
                );

                copyOptional(source, target, "alt");
                copyOptional(source, target, "width");
                copyOptional(source, target, "height");
            }

            case "video" -> {

                if (source.hasAttr("src")) {

                    mediaAttribute(
                        target,
                        "src",
                        resources.video(source.attr("src"))
                    );
                }

                if (source.hasAttr("poster")) {

                    mediaAttribute(
                        target,
                        "poster",
                        resources.image(source.attr("poster"))
                    );
                }

                for (String attribute : Set.of(
                        "controls", "muted", "loop",
                        "autoplay", "playsinline")) {

                    if (source.hasAttr(attribute)) {
                        target.attr(attribute, "");
                    }
                }

                target.attr("playsinline", "");
                target.attr("preload", "metadata");

                if (target.hasAttr("autoplay")) {
                    target.attr("muted", "");
                }

                copyOptional(source, target, "width");
                copyOptional(source, target, "height");
            }

            case "source" -> {

                if (!parent.normalName().equals("video")) {
                    throw invalid();
                }

                mediaAttribute(
                    target,
                    "src",
                    resources.video(source.attr("src"))
                );

                target.attr("type", "video/mp4");
            }

            case "a" -> {
                if (AdvertisementPackageResourcePolicy
                        .isLocalImageAnchor(source.attr("href"))) {

                    mediaAttribute(
                        target,
                        "href",
                        resources.image(source.attr("href"))
                    );

                    target.attr("target", "_blank");
                    target.attr("rel", "noopener noreferrer");
                    target.attr("referrerpolicy", "no-referrer");

                    break;
                }

                String href = source.attr("href");

                AdvertisementPackageResourcePolicy
                    .validateAnchor(href);

                charge(href.length());
                target.attr("href", href);

                if (!href.startsWith("#")) {
                    target.attr("target", "_blank");
                    target.attr("rel", "noopener noreferrer");
                    target.attr("referrerpolicy", "no-referrer");
                }
            }

            case "input" -> {
                String type = source.attr("type")
                    .toLowerCase(java.util.Locale.ROOT);

                if (!Set.of("checkbox", "radio").contains(type)) {
                    throw invalid();
                }

                target.attr("type", type);

                for (String attribute : Set.of(
                        "name", "value", "checked", "disabled")) {
                    copyOptional(source, target, attribute);
                }
            }

            case "label" ->
                copyOptional(source, target, "for");

            case "details" ->
                copyOptional(source, target, "open");

            case "button" ->
                target.attr("type", "button");

            default -> {
            }
        }

        for (Node child : source.childNodes()) {
            copy(child, target);
        }
    }

    private void copyAttributes(
            Element source,
            Element target) {

        if (source == null || target == null) {
            return;
        }

        for (String name : COMMON) {
            copyOptional(source, target, name);
        }

        if (source.hasAttr("style")) {

            String value = css.bindInlineStyle(
                source.attr("style")
            );

            charge(value.length());

            target.attr("style", value);
        }
    }

    private void copyOptional(
            Element source,
            Element target,
            String name) {

        if (source.hasAttr(name)) {

            String value = source.attr(name);

            charge(value.length());

            target.attr(name, value);
        }
    }

    private void appendStyle(
            Element parent,
            String value) {

        charge(value.length());

        parent.appendElement("style")
            .appendChild(new DataNode(value));
    }

    private void mediaAttribute(
            Element target,
            String name,
            String value) {

        charge(value.length());

        target.attr(name, value);
    }

    private void charge(long amount) {

        if (amount < 0
                || amount > MAX_DOCUMENT - budget) {

            throw invalid();
        }

        budget += amount;
    }

    private static IllegalArgumentException invalid() {

        return new IllegalArgumentException(
            "Invalid advertisement preview document"
        );
    }
}