package uz.osonmarket.analytics.validation;

import java.util.List;
import java.util.HashSet;
import java.util.UUID;

import org.springframework.stereotype.Component;

import uz.osonmarket.analytics.dto.request.AnalyticsEventRequest;
import uz.osonmarket.analytics.repository.AnalyticsCatalogRepository;
import uz.osonmarket.analytics.catalog.product.AnalyticsProductVisibility;
import uz.osonmarket.analytics.catalog.image.AnalyticsImageValidator;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;

@Component
public class AnalyticsCatalogValidator {

    private final AnalyticsCatalogRepository catalog;
    private final AnalyticsProductVisibility visibility;
    private final AnalyticsImageValidator images;

    public AnalyticsCatalogValidator(
            AnalyticsCatalogRepository catalog,
            AnalyticsProductVisibility visibility,
            AnalyticsImageValidator images) {

        this.catalog = catalog;
        this.visibility = visibility;
        this.images = images;
    }

    public void validate(
            List<AnalyticsEventRequest> events) {

        var products = new HashSet<UUID>();
        var categories = new HashSet<UUID>();
        var variants = new HashSet<VariantKey>();
        var imageKeys = new HashSet<ImageKey>();
        var categoryKeys = new HashSet<CategoryKey>();

        for (var event : events) {

            UUID productId = event.productId();
            UUID categoryId = event.categoryId();
            UUID variantId = event.variantId();
            UUID imageId = event.imageId();

            if (event.eventType().startsWith("PRODUCT_")
                    && productId == null) {

                fail("PRODUCT_ID_REQUIRED");
            }

            if (event.eventType().startsWith("CATEGORY_")
                    && categoryId == null) {

                fail("CATEGORY_ID_REQUIRED");
            }

            if ("PRODUCT_VARIANT_SELECTED".equals(
                    event.eventType())
                    && variantId == null) {

                fail("VARIANT_ID_REQUIRED");
            }

            if (productId != null
                    && products.add(productId)
                    && !visibility.isVisible(productId)) {

                fail("INVALID_PRODUCT");
            }

            if (categoryId != null
                    && categories.add(categoryId)
                    && !catalog.categoryExists(categoryId)) {

                fail("INVALID_CATEGORY");
            }

            if (variantId != null) {

                if (productId == null) {
                    fail("PRODUCT_ID_REQUIRED");
                }

                var key = new VariantKey(
                        variantId, productId);

                if (variants.add(key)
                        && !catalog.variantBelongsToProduct(
                            variantId, productId)) {

                    fail("INVALID_PRODUCT_VARIANT");
                }
            }

            if (imageId != null) {

                var key = new ImageKey(
                        imageId, productId, variantId);

                if (imageKeys.add(key)) {
                    images.validate(
                        imageId,
                        productId,
                        variantId);
                }
            }

            if (productId != null
                    && categoryId != null) {

                var key = new CategoryKey(
                        productId, categoryId);

                if (categoryKeys.add(key)
                        && !catalog.productBelongsToCategory(
                            productId, categoryId)) {

                    fail("INVALID_PRODUCT_CATEGORY");
                }
            }
        }
    }

    private void fail(String code) {
        throw new AnalyticsValidationException(code);
    }

    private record VariantKey(
            UUID variantId,
            UUID productId) {}

    private record ImageKey(
            UUID imageId,
            UUID productId,
            UUID variantId) {}

    private record CategoryKey(
            UUID productId,
            UUID categoryId) {}
}