package uz.osonmarket.analytics.registry;

import java.util.Map;
import java.util.HashMap;
import java.util.Optional;

import org.springframework.stereotype.Component;

import uz.osonmarket.analytics.enums.AnalyticsScreen;
import uz.osonmarket.analytics.enums.AnalyticsElementKind;

@Component
public class AnalyticsElementRegistry {

    private final Map<String, AnalyticsElementDefinition> elements;

    public AnalyticsElementRegistry() {

        Map<String, AnalyticsElementDefinition> registry =
                new HashMap<>();

        add(registry, AnalyticsScreen.HOME,
                AnalyticsElementKind.BUTTON,
                "HOME_REFRESH",
                "HOME_VIEW_ALL_PRODUCTS",
                "HOME_VIEW_ALL_CATEGORIES");

        add(registry, AnalyticsScreen.HOME,
                AnalyticsElementKind.BANNER,
                "HOME_PROMOTION_BANNER");

        add(registry, AnalyticsScreen.CATALOG,
                AnalyticsElementKind.CARD,
                "CATALOG_PRODUCT_CARD",
                "CATALOG_CATEGORY_CARD");

        add(registry, AnalyticsScreen.CATALOG,
                AnalyticsElementKind.BUTTON,
                "CATALOG_FILTER",
                "CATALOG_SORT",
                "CATALOG_REFRESH",
                "CATALOG_LOAD_MORE");

        add(registry, AnalyticsScreen.CATEGORIES,
                AnalyticsElementKind.CARD,
                "CATEGORY_CARD");

        add(registry, AnalyticsScreen.CATEGORY_DETAIL,
                AnalyticsElementKind.CARD,
                "CATEGORY_PRODUCT_CARD",
                "CATEGORY_CHILD_CARD");

        add(registry, AnalyticsScreen.PRODUCT_LIST,
                AnalyticsElementKind.CARD,
                "PRODUCT_LIST_CARD");

        add(registry, AnalyticsScreen.PRODUCT_DETAIL,
                AnalyticsElementKind.BUTTON,
                "PRODUCT_ADD_TO_CART",
                "PRODUCT_BUY_NOW",
                "PRODUCT_FAVORITE",
                "PRODUCT_SHARE",
                "PRODUCT_CONTACT_SUPPORT",
                "PRODUCT_QUANTITY_PLUS",
                "PRODUCT_QUANTITY_MINUS",
                "PRODUCT_DESCRIPTION_EXPAND",
                "PRODUCT_BACK");

        add(registry, AnalyticsScreen.PRODUCT_DETAIL,
                AnalyticsElementKind.SECTION,
                "PRODUCT_PRICE",
                "PRODUCT_DESCRIPTION_SECTION",
                "PRODUCT_VARIANT_SECTION",
                "PRODUCT_RECOMMENDATIONS",
                "PRODUCT_SPECIFICATIONS");

        add(registry, AnalyticsScreen.PRODUCT_DETAIL,
                AnalyticsElementKind.IMAGE,
                "PRODUCT_MAIN_IMAGE",
                "PRODUCT_THUMBNAIL");

        add(registry, AnalyticsScreen.PRODUCT_DETAIL,
                AnalyticsElementKind.SELECT,
                "PRODUCT_VARIANT_SELECT");

        add(registry, AnalyticsScreen.PRODUCT_GALLERY,
                AnalyticsElementKind.IMAGE,
                "GALLERY_IMAGE",
                "GALLERY_THUMBNAIL");

        add(registry, AnalyticsScreen.PRODUCT_GALLERY,
                AnalyticsElementKind.BUTTON,
                "GALLERY_NEXT",
                "GALLERY_PREVIOUS",
                "GALLERY_FULLSCREEN",
                "GALLERY_CLOSE");

        add(registry, AnalyticsScreen.PRODUCT_IMAGE_FULLSCREEN,
                AnalyticsElementKind.IMAGE,
                "FULLSCREEN_PRODUCT_IMAGE");

        add(registry, AnalyticsScreen.PRODUCT_IMAGE_FULLSCREEN,
                AnalyticsElementKind.BUTTON,
                "FULLSCREEN_CLOSE",
                "FULLSCREEN_ZOOM_IN",
                "FULLSCREEN_ZOOM_OUT");

        add(registry, AnalyticsScreen.SEARCH,
                AnalyticsElementKind.INPUT,
                "CATALOG_SEARCH_INPUT");

        add(registry, AnalyticsScreen.SEARCH,
                AnalyticsElementKind.BUTTON,
                "SEARCH_SUBMIT",
                "SEARCH_CLEAR",
                "SEARCH_CLOSE");

        add(registry, AnalyticsScreen.SEARCH_RESULTS,
                AnalyticsElementKind.CARD,
                "SEARCH_RESULT_PRODUCT");

        add(registry, AnalyticsScreen.SEARCH_RESULTS,
                AnalyticsElementKind.BUTTON,
                "SEARCH_RESULTS_LOAD_MORE",
                "SEARCH_CORRECTION_SELECT");

        add(registry, AnalyticsScreen.FAVORITES,
                AnalyticsElementKind.CARD,
                "FAVORITE_PRODUCT_CARD");

        add(registry, AnalyticsScreen.FAVORITES,
                AnalyticsElementKind.BUTTON,
                "FAVORITE_REMOVE",
                "FAVORITE_ADD_TO_CART");

        add(registry, AnalyticsScreen.CART,
                AnalyticsElementKind.BUTTON,
                "CART_QUANTITY_PLUS",
                "CART_QUANTITY_MINUS",
                "CART_REMOVE_ITEM",
                "CART_CLEAR",
                "CART_CHECKOUT",
                "CART_CONTINUE_SHOPPING",
                "CART_CLOSE");

        add(registry, AnalyticsScreen.CART,
                AnalyticsElementKind.CARD,
                "CART_PRODUCT_CARD");

        add(registry, AnalyticsScreen.CHECKOUT,
                AnalyticsElementKind.BUTTON,
                "CHECKOUT_CONTINUE",
                "CHECKOUT_CONFIRM",
                "CHECKOUT_CANCEL");

        add(registry, AnalyticsScreen.DELIVERY,
                AnalyticsElementKind.SELECT,
                "DELIVERY_METHOD_SELECT");

        add(registry, AnalyticsScreen.PAYMENT,
                AnalyticsElementKind.SELECT,
                "PAYMENT_METHOD_SELECT");

        add(registry, AnalyticsScreen.PAYMENT,
                AnalyticsElementKind.BUTTON,
                "PAYMENT_CONTINUE",
                "PAYMENT_CANCEL",
                "PAYMENT_RETRY");

        add(registry, AnalyticsScreen.ORDERS,
                AnalyticsElementKind.CARD,
                "ORDER_CARD");

        add(registry, AnalyticsScreen.ORDER_DETAIL,
                AnalyticsElementKind.BUTTON,
                "ORDER_CANCEL",
                "ORDER_CONTACT_SUPPORT",
                "ORDER_VIEW_PRODUCT");

        add(registry, AnalyticsScreen.CHAT,
                AnalyticsElementKind.BUTTON,
                "CHAT_OPEN",
                "CHAT_CLOSE",
                "CHAT_SEND",
                "CHAT_ATTACHMENT",
                "CHAT_VOICE",
                "CHAT_REACTION",
                "CHAT_REPLY");

        add(registry, AnalyticsScreen.NOTIFICATIONS,
                AnalyticsElementKind.CARD,
                "NOTIFICATION_CARD");

        add(registry, AnalyticsScreen.NOTIFICATIONS,
                AnalyticsElementKind.BUTTON,
                "NOTIFICATIONS_MARK_ALL_READ");

        add(registry, AnalyticsScreen.PROFILE,
                AnalyticsElementKind.BUTTON,
                "PROFILE_EDIT_OPEN",
                "PROFILE_AVATAR_OPEN",
                "PROFILE_ORDERS_OPEN",
                "PROFILE_SETTINGS_OPEN",
                "PROFILE_LOGOUT");

        add(registry, AnalyticsScreen.PROFILE_EDIT,
                AnalyticsElementKind.BUTTON,
                "PROFILE_SAVE",
                "PROFILE_EDIT_CANCEL");

        add(registry, AnalyticsScreen.SETTINGS,
                AnalyticsElementKind.SELECT,
                "SETTINGS_LANGUAGE_SELECT",
                "SETTINGS_THEME_SELECT");

        add(registry, AnalyticsScreen.ADVERTISEMENT,
                AnalyticsElementKind.BANNER,
                "ADVERTISEMENT_BANNER");

        add(registry, AnalyticsScreen.ADVERTISEMENT,
                AnalyticsElementKind.VIDEO,
                "ADVERTISEMENT_VIDEO");

        add(registry, AnalyticsScreen.ADVERTISEMENT,
                AnalyticsElementKind.BUTTON,
                "ADVERTISEMENT_DETAILS",
                "ADVERTISEMENT_CLOSE",
                "ADVERTISEMENT_ACTION");

        // Global navigation elements.

        for (AnalyticsScreen screen : AnalyticsScreen.values()) {

            add(registry, screen,
                    AnalyticsElementKind.MENU,
                    "GLOBAL_MENU");

            add(registry, screen,
                    AnalyticsElementKind.TAB,
                    "NAV_HOME",
                    "NAV_CATALOG",
                    "NAV_FAVORITES",
                    "NAV_CART",
                    "NAV_CHAT",
                    "NAV_PROFILE");

            add(registry, screen,
                    AnalyticsElementKind.SCROLL_CONTAINER,
                    "PAGE_SCROLL");

            add(registry, screen,
                    AnalyticsElementKind.BUTTON,
                    "GLOBAL_BACK",
                    "GLOBAL_REFRESH");
        }

        // UI_REGISTRY_ALIGNMENT_V1

        for (AnalyticsScreen screen : AnalyticsScreen.values()) {

            addMissing(registry, screen,
                    AnalyticsElementKind.BUTTON,
                    "HEADER_LOGO",
                    "HEADER_CATALOG",
                    "HEADER_SEARCH",
                    "HEADER_FAVORITES",
                    "HEADER_CART",
                    "HEADER_PROFILE",
                    "HEADER_NOTIFICATIONS",
                    "BOTTOM_NAV_HOME",
                    "BOTTOM_NAV_CATALOG",
                    "BOTTOM_NAV_FAVORITES",
                    "BOTTOM_NAV_CART",
                    "BOTTOM_NAV_PROFILE",
                    "FLOATING_CART",
                    "CONTACT_LINK",
                    "HELP_LINK");

            addMissing(registry, screen,
                    AnalyticsElementKind.MENU,
                    "SIDE_MENU",
                    "PROFILE_MENU");

            addMissing(registry, screen,
                    AnalyticsElementKind.SELECT,
                    "LANGUAGE_SELECTOR",
                    "THEME_SELECTOR");
        }

        for (AnalyticsScreen screen : new AnalyticsScreen[] {
                AnalyticsScreen.HOME,
                AnalyticsScreen.CATALOG,
                AnalyticsScreen.CATEGORY_DETAIL,
                AnalyticsScreen.PRODUCT_LIST,
                AnalyticsScreen.SEARCH_RESULTS,
                AnalyticsScreen.FAVORITES
        }) {

            addMissing(registry, screen,
                    AnalyticsElementKind.CARD,
                    "PRODUCT_CARD",
                    "CATALOG_CATEGORY");

            addMissing(registry, screen,
                    AnalyticsElementKind.BUTTON,
                    "PRODUCT_FAVORITE",
                    "PRODUCT_ADD_TO_CART");

            addMissing(registry, screen,
                    AnalyticsElementKind.SELECT,
                    "CATALOG_FILTER",
                    "CATALOG_SORT");
        }

        addMissing(registry, AnalyticsScreen.PRODUCT_DETAIL,
                AnalyticsElementKind.SECTION,
                "PRODUCT_GALLERY",
                "PRODUCT_DESCRIPTION");

        addMissing(registry, AnalyticsScreen.PRODUCT_DETAIL,
                AnalyticsElementKind.SELECT,
                "PRODUCT_VARIANT");

        addMissing(registry, AnalyticsScreen.PRODUCT_DETAIL,
                AnalyticsElementKind.BUTTON,
                "PRODUCT_SUPPORT",
                "PRODUCT_FAVORITE",
                "PRODUCT_ADD_TO_CART",
                "PRODUCT_BUY_NOW",
                "PRODUCT_SHARE");

        addMissing(registry, AnalyticsScreen.CART,
                AnalyticsElementKind.BUTTON,
                "CART_ITEM_REMOVE",
                "CART_QUANTITY_INCREASE",
                "CART_QUANTITY_DECREASE",
                "CART_CHECKOUT");

        addMissing(registry, AnalyticsScreen.ORDERS,
                AnalyticsElementKind.CARD,
                "ORDER_CARD");

        addMissing(registry, AnalyticsScreen.ORDER_DETAIL,
                AnalyticsElementKind.SECTION,
                "ORDER_DETAILS");

        addMissing(registry, AnalyticsScreen.NOTIFICATIONS,
                AnalyticsElementKind.CARD,
                "NOTIFICATION_CARD");

        addMissing(registry, AnalyticsScreen.PROFILE,
                AnalyticsElementKind.BUTTON,
                "PROFILE_EDIT",
                "PROFILE_AVATAR");

        addMissing(registry, AnalyticsScreen.SETTINGS,
                AnalyticsElementKind.SELECT,
                "SETTINGS_LANGUAGE",
                "SETTINGS_THEME");

        addMissing(registry, AnalyticsScreen.ADVERTISEMENT,
                AnalyticsElementKind.BUTTON,
                "ADVERTISEMENT_DETAILS",
                "ADVERTISEMENT_CLOSE");

        addMissing(registry, AnalyticsScreen.CATALOG,
                AnalyticsElementKind.INPUT,
                "CATALOG_SEARCH_INPUT");

        addMissing(registry, AnalyticsScreen.SEARCH,
                AnalyticsElementKind.INPUT,
                "CATALOG_SEARCH_INPUT");

        elements = Map.copyOf(registry);
    }

    private void addMissing(
            Map<String, AnalyticsElementDefinition> registry,
            AnalyticsScreen screen,
            AnalyticsElementKind kind,
            String... codes) {

        for (String code : codes) {

            registry.putIfAbsent(
                    key(screen.name(), code),
                    new AnalyticsElementDefinition(
                            code, screen, kind));
        }
    }

    private void add(
            Map<String, AnalyticsElementDefinition> registry,
            AnalyticsScreen screen,
            AnalyticsElementKind kind,
            String... codes) {

        for (String code : codes) {

            String key = key(screen.name(), code);

            var definition =
                    new AnalyticsElementDefinition(
                        code, screen, kind);

            if (registry.putIfAbsent(
                    key, definition) != null) {

                throw new IllegalStateException(
                    "Duplicate analytics element: " + key);
            }
        }
    }

    public Optional<AnalyticsElementDefinition> find(
            String screen,
            String code) {

        if (screen == null || code == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(
                elements.get(key(screen, code)));
    }

    public int size() {
        return elements.size();
    }

    private String key(String screen, String code) {
        return screen + ":" + code;
    }
}