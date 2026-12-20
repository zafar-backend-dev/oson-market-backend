package uz.osonmarket.advertising.admin;

import java.nio.charset.StandardCharsets;
import java.util.Set;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

final class AdvertisementHtmlPolicy {

    private static final int MAX_BYTES = 262144;
    private static final int MAX_ELEMENTS = 2000;

    private static final Set<String> TAGS = Set.of(
        "html", "head", "body", "title", "style",
        "div", "span", "section", "article",
        "header", "footer", "main",
        "h1", "h2", "h3", "h4", "h5", "h6",
        "p", "strong", "b", "em", "i", "small",
        "br", "hr", "ul", "ol", "li",
        "figure", "figcaption", "blockquote"
    );

    private static final Set<String> ATTRIBUTES = Set.of(
        "class", "id", "style", "title",
        "lang", "dir", "role", "aria-label", "aria-hidden"
    );

    private AdvertisementHtmlPolicy() {}

    static boolean hasAllowedStructure(String html) {

        if (html == null || html.isBlank()
            || html.indexOf('\0') >= 0
            || html.length() > MAX_BYTES
            || html.getBytes(StandardCharsets.UTF_8).length
                > MAX_BYTES) {
            return false;
        }

        var document = Jsoup.parse(html.replace("initial-scale=1.0", "initial-scale=1"));
        var elements = document.getAllElements();

        if (elements.size() > MAX_ELEMENTS) {
            return false;
        }

        for (Element element : elements) {

            if (element == document) {
                continue;
            }

            if ("meta".equals(element.normalName())) {
                if (!isAllowedMeta(element)) {
                    return false;
                }
                continue;
            }

            if (!TAGS.contains(element.normalName())) {
                return false;
            }

            if ("style".equals(element.normalName())
                && !AdvertisementCssPolicy.allowsStylesheet(
                    element.data()
                )) {
                return false;
            }

            if (element.hasAttr("style")
                && !AdvertisementCssPolicy.allowsInlineStyle(
                    element.attr("style")
                )) {
                return false;
            }

            for (var attribute : element.attributes()) {
                if (!ATTRIBUTES.contains(attribute.getKey())) {
                    return false;
                }
            }
        }

        return true;
    }

    static String normalizeHtml(String html) {

        if (!hasAllowedStructure(html)) {
            throw new IllegalArgumentException(
                "Invalid advertisement HTML"
            );
        }

        var document = Jsoup.parse(html.replace("initial-scale=1.0", "initial-scale=1"));

        document.select("meta").remove();

        removeComments(document);

        document.outputSettings()
            .prettyPrint(false)
            .charset(StandardCharsets.UTF_8);

        String normalized = document.outerHtml();

        if (!hasAllowedStructure(normalized)) {
            throw new IllegalArgumentException(
                "Invalid normalized advertisement HTML"
            );
        }

        return normalized;
    }

    private static void removeComments(
        org.jsoup.nodes.Node root
    ) {
        var pending =
            new java.util.ArrayDeque<org.jsoup.nodes.Node>();

        pending.add(root);

        while (!pending.isEmpty()) {
            var node = pending.removeFirst();

            for (var child :
                new java.util.ArrayList<>(node.childNodes())) {

                if (child instanceof org.jsoup.nodes.Comment) {
                    child.remove();
                } else {
                    pending.addLast(child);
                }
            }
        }
    }

    private static boolean isAllowedMeta(Element element) {
        if (element.attributes().size() == 1
            && element.hasAttr("charset")) {
            return "UTF-8".equalsIgnoreCase(
                element.attr("charset").strip()
            );
        }

        return element.attributes().size() == 2
            && element.hasAttr("name")
            && element.hasAttr("content")
            && "viewport".equalsIgnoreCase(
                element.attr("name")
            )
            && "width=device-width,initial-scale=1".equals(
                element.attr("content").replace(" ", "")
            );
    }
}
