package uz.osonmarket.advertising.admin;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import uz.osonmarket.auth.api.AuthException;

import static org.junit.jupiter.api.Assertions.*;

class AdvertisementTargetPolicyTest {

    @Test
    void optionalTarget() {
        assertNull(AdvertisementTargetPolicy.normalize(null));
        assertNull(AdvertisementTargetPolicy.normalize(""));
        assertNull(AdvertisementTargetPolicy.normalize(" "));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/",
        "/catalog",
        "/about",
        "/branches",
        "/products/test-product",
        "/catalog?category=test-category",
        "https://example.com",
        "https://example.com/campaign?id=12",
        "https://t.me/example",
        "https://www.instagram.com/example/"
    })
    void acceptsAllowedTargets(String url) {
        assertEquals(
            url,
            AdvertisementTargetPolicy.normalize(url)
        );
    }

    @Test
    void convertsOwnWebsiteProduct() {
        assertEquals(
            "/products/test-product",
            AdvertisementTargetPolicy.normalize(
                "https://osonmarket24.uz/products/test-product"
            )
        );
    }

    @Test
    void convertsOwnWebsiteCategory() {
        assertEquals(
            "/catalog?category=abc",
            AdvertisementTargetPolicy.normalize(
                "https://osonmarket24.uz/catalog?category=abc"
            )
        );
    }

    @Test
    void convertsOwnWebsiteHome() {
        assertEquals(
            "/",
            AdvertisementTargetPolicy.normalize(
                "https://osonmarket24.uz"
            )
        );
    }

    @Test
    void convertsWwwWebsiteProduct() {
        assertEquals(
            "/products/test-product",
            AdvertisementTargetPolicy.normalize(
                "https://www.osonmarket24.uz/products/test-product"
            )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "javascript:alert(1)",
        "data:text/html,test",
        "file:///test",
        "http://example.com",
        "//example.com",
        "/admin",
        "/admin/advertisements",
        "/delete-account",
        "/orders",
        "/profile",
        "/catalog?openCart=1",
        "/catalog?checkout=1",
        "/catalog?category=abc&checkout=1",
        "/products/../admin",
        "/products/%2e%2e",
        "https://user@example.com",
        "https://example.com:8080",
        "https://localhost",
        "https://127.0.0.1",
        "https://example.local",
        "https://example.internal",
        "https://api.osonmarket24.uz",
        "https://osonmarket24.uz/admin",
        "https://osonmarket24.uz/delete-account",
        "https://example.trycloudflare.com",
        "https://osonmarket24.uz/catalog#checkout",
        "https://example.com\\admin",
        "https://example.com/test path"
    })
    void rejectsUnsafeTargets(String url) {
        assertThrows(
            AuthException.class,
            () -> AdvertisementTargetPolicy.normalize(url)
        );
    }

    @Test
    void rejectsOversizedTarget() {
        assertThrows(
            AuthException.class,
            () -> AdvertisementTargetPolicy.normalize(
                "https://example.com/" + "a".repeat(2048)
            )
        );
    }
}