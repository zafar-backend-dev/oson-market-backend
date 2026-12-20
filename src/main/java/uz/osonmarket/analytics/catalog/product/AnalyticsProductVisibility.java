package uz.osonmarket.analytics.catalog.product;

import java.util.UUID;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Component;

import uz.osonmarket.domain.catalog.Product;
import uz.osonmarket.catalog.customer.tree.CatalogTreeService;

@Component
public class AnalyticsProductVisibility {

    private final EntityManager entityManager;
    private final CatalogTreeService catalog;

    public AnalyticsProductVisibility(
            EntityManager entityManager,
            CatalogTreeService catalog) {

        this.entityManager = entityManager;
        this.catalog = catalog;
    }

    public boolean isVisible(UUID productId) {

        Product product = entityManager.find(
                Product.class,
                productId);

        return product != null
                && catalog.visible(product);
    }
}