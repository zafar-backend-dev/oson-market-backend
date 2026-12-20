package uz.osonmarket.advertising.admin;

import java.util.Locale;
import java.util.Set;
import java.nio.charset.StandardCharsets;

import com.helger.css.ECSSVersion;
import com.helger.css.decl.*;
import com.helger.css.decl.visit.CSSVisitor;
import com.helger.css.decl.visit.DefaultCSSVisitor;
import com.helger.css.reader.CSSReader;
import com.helger.css.reader.CSSReaderSettings;
import com.helger.css.reader.CSSReaderDeclarationList;

final class AdvertisementCssPolicy {

    private static final int MAX_BYTES = 65536;
    private static final int MAX_DECLARATIONS = 1500;

    private static final Set<String> FUNCTIONS = Set.of(
        "rgb", "rgba", "hsl", "hsla",
        "linear-gradient", "radial-gradient",
        "repeating-linear-gradient",
        "repeating-radial-gradient",
        "translate", "translatex", "translatey",
        "translate3d", "scale", "scalex", "scaley",
        "rotate", "rotatex", "rotatey",
        "skew", "skewx", "skewy",
        "calc", "min", "max", "clamp",
        "repeat", "minmax", "fit-content",
        "cubic-bezier", "steps", "var",
        "matrix", "matrix3d"
    );

    private AdvertisementCssPolicy() {}

    private static CSSReaderSettings settings() {
        return new CSSReaderSettings()
            .setCSSVersion(ECSSVersion.CSS30)
            .setBrowserCompliantMode(false);
    }

    private static boolean validInput(String css) {
        if (css == null
            || css.length() > MAX_BYTES
            || css.getBytes(StandardCharsets.UTF_8).length
                > MAX_BYTES) {
            return false;
        }

        String lower = css.toLowerCase(Locale.ROOT);

        if (lower.contains("\\")
            || lower.contains("/*")
            || lower.contains("</")
            || lower.contains("<")
            || lower.contains(">")
            || lower.contains("@import")
            || lower.contains("@namespace")
            || lower.contains("@font-face")
            || lower.contains("javascript:")
            || lower.contains("expression(")) {
            return false;
        }

        return css.chars().noneMatch(c ->
            c < 32 && c != 9 && c != 10 && c != 13
            || c == 127
        );
    }

    static boolean allowsStylesheet(String css) {
        return allowsStylesheet(css, path -> false);
    }

    static boolean allowsStylesheet(
            String css,
            java.util.function.Predicate<String> localImage) {
        if (!validInput(css)) {
            return false;
        }

        if (css.isBlank()) {
            return true;
        }

        try {
            if (!CSSReader.isValidCSS(
                css, ECSSVersion.CSS30)) {
                return false;
            }

            var sheet = CSSReader.readFromStringReader(
                css, settings()
            );

            if (sheet == null
                || sheet.hasImportRules()
                || sheet.hasNamespaceRules()) {
                return false;
            }

            var visitor = new PolicyVisitor(localImage);
            CSSVisitor.visitCSS(sheet, visitor);

            return visitor.allowed;
        } catch (RuntimeException | StackOverflowError ex) {
            return false;
        }
    }

    static boolean allowsInlineStyle(String css) {
        return allowsInlineStyle(css, path -> false);
    }

    static boolean allowsInlineStyle(
            String css,
            java.util.function.Predicate<String> localImage) {
        if (!validInput(css)) {
            return false;
        }

        if (css.isBlank()) {
            return true;
        }

        try {
            if (!CSSReaderDeclarationList.isValidCSS(
                css, ECSSVersion.CSS30)) {
                return false;
            }

            var declarations =
                CSSReaderDeclarationList.readFromString(
                    css, settings()
                );

            if (declarations == null) {
                return false;
            }

            var visitor = new PolicyVisitor(localImage);

            CSSVisitor.visitAllDeclarations(
                declarations, visitor
            );

            return visitor.allowed;
        } catch (RuntimeException | StackOverflowError ex) {
            return false;
        }
    }

    private static boolean allowsExpression(
        CSSExpression expression, int depth, java.util.function.Predicate<String> localImage
    ) {
        if (expression == null || depth > 16
            || expression.getMemberCount() > 256) {
            return false;
        }

        for (var member : expression.getAllMembers()) {
            if (member instanceof CSSExpressionMemberTermURI uri) {
                if (depth != 0
                        || !localImage.test(uri.getURIString())) {
                    return false;
                }
                continue;
            }

            if (member instanceof CSSExpressionMemberFunction fn) {
                String name = fn.getFunctionName()
                    .toLowerCase(Locale.ROOT);

                if (!FUNCTIONS.contains(name)
                    || !allowsExpression(
                        fn.getExpression(), depth + 1, localImage
                    )) {
                    return false;
                }
            } else {
                String type = member.getClass().getSimpleName();

                if (!type.equals("CSSExpressionMemberTermSimple")
                    && !type.equals("CSSExpressionMemberTermString")
                    && !type.equals("ECSSExpressionOperator")) {
                    return false;
                }
            }
        }

        return true;
    }

    private static final class PolicyVisitor
        extends DefaultCSSVisitor {

        private boolean allowed = true;
        private int declarations;

        private final java.util.function.Predicate<String> localImage;

        private PolicyVisitor(
                java.util.function.Predicate<String> localImage) {
            this.localImage = java.util.Objects.requireNonNull(localImage);
        }

        @Override
        public void onDeclaration(CSSDeclaration declaration) {
            declarations++;

            String property = declaration.getProperty()
                .toLowerCase(Locale.ROOT);

            if (declarations > MAX_DECLARATIONS
                || property.equals("behavior")
                || property.equals("-moz-binding")
                || property.equals("src")
                || !allowsExpression(
                    declaration.getExpression(), 0,
                    path -> (property.equals("background")
                        || property.equals("background-image"))
                        && localImage.test(path)
                )) {
                allowed = false;
            }
        }

        @Override
        public void onImport(CSSImportRule rule) {
            allowed = false;
        }

        @Override
        public void onNamespace(CSSNamespaceRule rule) {
            allowed = false;
        }

        @Override
        public void onBeginFontFaceRule(CSSFontFaceRule rule) {
            allowed = false;
        }

        @Override
        public void onBeginPageRule(CSSPageRule rule) {
            allowed = false;
        }

        @Override
        public void onBeginViewportRule(CSSViewportRule rule) {
            allowed = false;
        }

        @Override
        public void onBeginSupportsRule(CSSSupportsRule rule) {
            allowed = false;
        }

        @Override
        public void onUnknownRule(CSSUnknownRule rule) {
            allowed = false;
        }
    }
}