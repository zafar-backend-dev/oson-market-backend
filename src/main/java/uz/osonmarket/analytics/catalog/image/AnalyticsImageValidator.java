package uz.osonmarket.analytics.catalog.image;

import java.util.UUID;

import org.springframework.stereotype.Component;

import uz.osonmarket.analytics.repository.AnalyticsCatalogRepository;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;

@Component
public class AnalyticsImageValidator {

    private final AnalyticsCatalogRepository catalog;

    public AnalyticsImageValidator(
            AnalyticsCatalogRepository catalog) {

        this.catalog = catalog;
    }

    public void validate(
            UUID imageId,
            UUID productId,
            UUID variantId) {

        if (imageId == null) {
            return;
        }

        if (productId == null
                || !catalog.imageBelongsToProduct(
                    imageId, productId)) {

            throw new AnalyticsValidationException(
                    "INVALID_PRODUCT_IMAGE");
        }

        if (variantId != null
                && !catalog.imageBelongsToVariant(
                    imageId, variantId)) {

            throw new AnalyticsValidationException(
                    "INVALID_VARIANT_IMAGE");
        }
    }
}