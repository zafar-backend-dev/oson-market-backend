package uz.osonmarket.advertising.admin;

import java.nio.charset.StandardCharsets;

final class AdvertisementPackageCssComments {

    private static final int MAX_BYTES = 65536;

    private AdvertisementPackageCssComments() {}

    static String normalize(String css) {

        if (css == null
                || css.getBytes(StandardCharsets.UTF_8).length
                    > MAX_BYTES
                || css.indexOf('\\') >= 0) {
            throw invalid();
        }

        if (css.chars().anyMatch(c ->
                c < 32 && c != 9 && c != 10 && c != 13
                || c == 127)) {
            throw invalid();
        }

        StringBuilder result = new StringBuilder();
        char quote = 0;

        for (int i = 0; i < css.length(); i++) {

            char current = css.charAt(i);

            if (quote != 0) {

                result.append(current);

                if (current == quote) {
                    quote = 0;
                }

                continue;
            }

            if (current == '\'' || current == '"') {
                quote = current;
                result.append(current);
                continue;
            }

            if (current == '/'
                    && i + 1 < css.length()
                    && css.charAt(i + 1) == '*') {

                int end = css.indexOf("*/", i + 2);

                if (end < 0) {
                    throw invalid();
                }

                String comment = css.substring(i + 2, end);

                if (comment.contains("/*")
                        || comment.indexOf('<') >= 0
                        || comment.indexOf('>') >= 0) {
                    throw invalid();
                }

                result.append(' ');
                i = end + 1;
                continue;
            }

            if (current == '*'
                    && i + 1 < css.length()
                    && css.charAt(i + 1) == '/') {
                throw invalid();
            }

            result.append(current);
        }

        if (quote != 0) {
            throw invalid();
        }

        return result.toString();
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException(
            "Invalid advertisement CSS comment"
        );
    }
}