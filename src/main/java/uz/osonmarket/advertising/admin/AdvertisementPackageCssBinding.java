package uz.osonmarket.advertising.admin;

import java.util.Objects;
import java.util.Locale;

import com.helger.css.ECSSVersion;
import com.helger.css.decl.CSSDeclaration;
import com.helger.css.decl.CSSExpressionMemberTermURI;
import com.helger.css.decl.visit.CSSVisitor;
import com.helger.css.decl.visit.DefaultCSSVisitor;
import com.helger.css.reader.CSSReader;
import com.helger.css.reader.CSSReaderSettings;
import com.helger.css.reader.CSSReaderDeclarationList;
import com.helger.css.writer.CSSWriter;
import com.helger.css.writer.CSSWriterSettings;

final class AdvertisementPackageCssBinding {

    private static final long MAX_OUTPUT =
        16L * 1024 * 1024;

    private final AdvertisementPackageResourceBinding resources;

    AdvertisementPackageCssBinding(
            AdvertisementPackageResourceBinding resources) {

        this.resources = Objects.requireNonNull(resources);
    }

    String stylesheet(String path) {

        return bindStylesheet(
            resources.stylesheet(path)
        );
    }

    String bindStylesheet(String input) {

        String css = normalize(input);

        if (!AdvertisementCssPolicy.allowsStylesheet(
                css, resources::hasImage)) {
            throw invalid();
        }

        if (css.isBlank()) {
            return "";
        }

        var sheet = CSSReader.readFromStringReader(
            css, readerSettings()
        );

        if (sheet == null
                || sheet.hasImportRules()
                || sheet.hasNamespaceRules()) {
            throw invalid();
        }

        var visitor = new BindingVisitor();

        CSSVisitor.visitCSS(sheet, visitor);

        String output = new CSSWriter(writerSettings())
            .setWriteHeaderText(false)
            .setWriteFooterText(false)
            .getCSSAsString(sheet);

        return checkedOutput(output);
    }

    String bindInlineStyle(String input) {

        String css = normalize(input);

        if (!AdvertisementCssPolicy.allowsInlineStyle(
                css, resources::hasImage)) {
            throw invalid();
        }

        if (css.isBlank()) {
            return "";
        }

        var declarations =
            CSSReaderDeclarationList.readFromString(
                css, readerSettings()
            );

        if (declarations == null) {
            throw invalid();
        }

        var visitor = new BindingVisitor();

        CSSVisitor.visitAllDeclarations(
            declarations, visitor
        );

        var output = new StringBuilder();
        var settings = writerSettings();

        for (var declaration : declarations) {

            String value = declaration.getAsCSSString(
                settings, 0
            );

            if ((long) output.length()
                    + value.length() + 1 > MAX_OUTPUT) {
                throw invalid();
            }

            output.append(value);

            if (!value.stripTrailing().endsWith(";")) {
                output.append(';');
            }
        }

        return checkedOutput(output.toString());
    }

    private final class BindingVisitor
            extends DefaultCSSVisitor {

        private long embeddedCharacters;

        @Override
        public void onDeclaration(
                CSSDeclaration declaration) {

            String property = declaration.getProperty()
                .toLowerCase(Locale.ROOT);

            for (var member :
                    declaration.getExpression()
                        .getAllMembers()) {

                if (member instanceof
                        CSSExpressionMemberTermURI uri) {

                    if (!property.equals("background")
                            && !property.equals(
                                "background-image")) {
                        throw invalid();
                    }

                    String path = uri.getURIString();

                    if (!resources.hasImage(path)) {
                        throw invalid();
                    }

                    String data = resources.image(path);

                    embeddedCharacters += data.length();

                    if (embeddedCharacters > MAX_OUTPUT) {
                        throw invalid();
                    }

                    uri.setURIString(data);
                }
            }
        }
    }

    private static CSSReaderSettings readerSettings() {

        return new CSSReaderSettings()
            .setCSSVersion(ECSSVersion.CSS30)
            .setBrowserCompliantMode(false);
    }

    private static CSSWriterSettings writerSettings() {

        return new CSSWriterSettings(ECSSVersion.CSS30)
            .setQuoteURLs(true)
            .setOptimizedOutput(false)
            .setRemoveUnnecessaryCode(false);
    }

    private static String normalize(String css) {

        if (css == null) {
            throw invalid();
        }

        return AdvertisementPackageCssComments
            .normalize(css);
    }

    private static String checkedOutput(String css) {

        if (css == null
                || css.length() > MAX_OUTPUT
                || css.indexOf('<') >= 0
                || css.indexOf('>') >= 0
                || css.indexOf('\0') >= 0) {
            throw invalid();
        }

        return css;
    }

    private static IllegalArgumentException invalid() {

        return new IllegalArgumentException(
            "Invalid advertisement CSS binding"
        );
    }
}