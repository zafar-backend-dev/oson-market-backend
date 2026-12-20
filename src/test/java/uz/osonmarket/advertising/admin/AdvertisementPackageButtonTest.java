package uz.osonmarket.advertising.admin;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdvertisementPackageButtonTest {

    private void validate(String html) {
        AdvertisementPackageResourcePolicy
            .validateResources(Map.of(
                "index.html",
                html.getBytes(StandardCharsets.UTF_8)
            ));
    }

    @Test
    void allowsNormalButton() {
        assertDoesNotThrow(() -> validate(
            "<button type='button'>More</button>"
        ));
    }

    @Test
    void allowsStyledButton() {
        assertDoesNotThrow(() -> validate(
            "<button type='button' class='cta' " +
            "id='details' aria-label='More' " +
            "style='color:green'>More</button>"
        ));
    }

    @Test
    void allowsDisabledButton() {
        assertDoesNotThrow(() -> validate(
            "<button type='button' disabled>More</button>"
        ));
    }

    @Test
    void rejectsSubmitButton() {
        assertThrows(IllegalArgumentException.class,
            () -> validate(
                "<button type='submit'>Submit</button>"
            ));
    }

    @Test
    void rejectsResetButton() {
        assertThrows(IllegalArgumentException.class,
            () -> validate(
                "<button type='reset'>Reset</button>"
            ));
    }

    @Test
    void rejectsImplicitButtonType() {
        assertThrows(IllegalArgumentException.class,
            () -> validate("<button>Submit</button>"));
    }

    @Test
    void rejectsInlineEventHandler() {
        assertThrows(IllegalArgumentException.class,
            () -> validate(
                "<button type='button' " +
                "onclick='alert(1)'>More</button>"
            ));
    }

    @Test
    void rejectsFormAction() {
        assertThrows(IllegalArgumentException.class,
            () -> validate(
                "<button type='button' " +
                "formaction='https://example.com'>" +
                "More</button>"
            ));
    }

    @Test
    void rejectsPasswordInput() {
        assertThrows(IllegalArgumentException.class,
            () -> validate(
                "<input type='password'>"
            ));
    }

    @Test
    void rejectsEmailInput() {
        assertThrows(IllegalArgumentException.class,
            () -> validate(
                "<input type='email'>"
            ));
    }

    @Test
    void rejectsForm() {
        assertThrows(IllegalArgumentException.class,
            () -> validate(
                "<form><button type='button'>" +
                "More</button></form>"
            ));
    }

    @Test
    void rejectsExternalLink() {
        assertThrows(IllegalArgumentException.class,
            () -> validate(
                "<a href='https://example.com'>More</a>"
            ));
    }
}