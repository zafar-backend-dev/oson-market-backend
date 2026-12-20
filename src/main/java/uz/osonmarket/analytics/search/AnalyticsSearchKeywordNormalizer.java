package uz.osonmarket.analytics.search;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Component;

@Component
public class AnalyticsSearchKeywordNormalizer {

    private static final int MAX_LENGTH = 120;

    public Optional<String> normalize(String input) {

        if (input == null
                || input.length() > MAX_LENGTH) {

            return Optional.empty();
        }

        String value = Normalizer.normalize(
                input,
                Normalizer.Form.NFKC
        ).strip().toLowerCase(Locale.ROOT);

        value = value.replace('\u2018', '\'')
                     .replace('\u2019', '\'')
                     .replace('\u02BB', '\'')
                     .replace('\u02BC', '\'')
                     .replaceAll("\\s+", " ");

        if (value.isBlank()
                || value.length() > MAX_LENGTH) {

            return Optional.empty();
        }

        if (!value.matches(
                "[\\p{L}\\p{M}\\p{N} '\\-]+")) {

            return Optional.empty();
        }

        long digits = value.codePoints()
                .filter(Character::isDigit)
                .count();

        if (digits > 6) {
            return Optional.empty();
        }

        if (value.codePoints()
                .noneMatch(Character::isLetter)) {

            return Optional.empty();
        }

        return Optional.of(value);
    }
}