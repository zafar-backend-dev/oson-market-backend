package uz.osonmarket.catalog.admin.product;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.osonmarket.auth.persistence.AuthLocks;
import uz.osonmarket.catalog.admin.shared.CatalogPersistence;
import uz.osonmarket.catalog.admin.shared.Entry;
import uz.osonmarket.catalog.persistence.ProductRepository;
import uz.osonmarket.domain.catalog.Brand;
import uz.osonmarket.domain.catalog.Category;
import uz.osonmarket.domain.catalog.Product;
import uz.osonmarket.domain.catalog.ProductTranslation;
import uz.osonmarket.domain.reference.Language;

@Service
public class ProductAdminService {
    private final CatalogPersistence persistence;
    private final ProductRepository repository;
    private final AuthLocks locks;
    private final EntityManager em;

    public ProductAdminService(CatalogPersistence persistence, ProductRepository repository, AuthLocks locks, EntityManager em) {
        this.persistence = persistence;
        this.repository = repository;
        this.locks = locks;
        this.em = em;
    }

    @Transactional(readOnly = true)
    public PagedModel<Entry<ProductInput>> listProduct(Pageable pageable, UUID categoryId) {
        Pageable page = persistence.page(pageable);
        var result = categoryId == null ? repository.findAll(page) : repository.findByCategories_Id(categoryId, page);
        return new PagedModel<>(result.map(this::productView));
    }

    @Transactional(readOnly = true)
    public Entry<ProductInput> getProduct(UUID id) {
        return productView(persistence.require(Product.class, id));
    }

    @Transactional
    public Entry<ProductInput> saveProduct(UUID id, ProductInput input) {
        if (id != null) {
            locks.lock("catalog:product:" + id);
        }
        Product entity = id == null ? new Product() : persistence.require(Product.class, id);
        entity.setSlug(input.slug().strip());
        entity.setBrand(persistence.optional(Brand.class, input.brandId()));
        var categories = input.categoryIds().stream().map(categoryId -> persistence.require(Category.class, categoryId)).toList();
        entity.getCategories().retainAll(categories);
        entity.getCategories().addAll(categories);
        entity.setStatus(input.status().strip());
        entity.setProductKind(input.productKind());
        entity.setWarrantyMonths(input.warrantyMonths());
        Instant now = Instant.now();
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(now);
        }
        entity.setUpdatedAt(now);
        try {
            repository.saveAndFlush(entity);
            saveText(entity, "uz", input.uz());
            saveText(entity, "ru", input.ru());
            repository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw persistence.failedConflict();
        }
        return productView(entity);
    }

    // ADMIN-08.9.2: atomic bulk product status update.
    @Transactional
    public int updateBulkStatus(BulkProductStatusRequest input) {
        if (input == null
                || input.productIds() == null
                || input.productIds().isEmpty()
                || input.productIds().size() > 50
                || input.status() == null
                || !java.util.Set.of(
                        "ACTIVE", "DRAFT", "ARCHIVED"
                ).contains(input.status())
                || input.productIds().stream()
                        .anyMatch(java.util.Objects::isNull)) {
            throw new uz.osonmarket.auth.api.AuthException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "request.invalid"
            );
        }

        var ids = input.productIds().stream()
                .distinct()
                .sorted()
                .toList();

        if (ids.size() != input.productIds().size()) {
            throw new uz.osonmarket.auth.api.AuthException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "request.invalid"
            );
        }

        // Same lock namespace as existing edit/delete operations.
        // Deterministic ordering for concurrent bulk requests.
        for (UUID id : ids) {
            locks.lock("catalog:product:" + id);
        }

        // Resolve every product before changing any status.
        var entities = ids.stream()
                .map(id -> persistence.require(Product.class, id))
                .toList();

        Instant now = Instant.now();
        int changed = 0;

        for (Product product : entities) {
            if (!input.status().equals(product.getStatus())) {
                product.setStatus(input.status());
                product.setUpdatedAt(now);
                changed++;
            }
        }

        try {
            repository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw persistence.failedConflict();
        }

        return changed;
    }

    private Entry<ProductInput> productView(Product entity) {
        return new Entry<>(entity.getId(), new ProductInput(entity.getSlug(), persistence.id(entity.getBrand()),
                entity.getCategories().stream().map(Category::getId).collect(Collectors.toSet()),
                entity.getStatus(), entity.getProductKind(), entity.getWarrantyMonths(), text(entity, "uz"), text(entity, "ru")));
    }

    void deleteTranslations(UUID id) {
        em.createQuery("delete from ProductTranslation t where t.product.id = :id").setParameter("id", id).executeUpdate();
    }

    private ProductTranslation translation(Product product, String language) {
        return em.createQuery("select t from ProductTranslation t where t.product = :product and t.language.code = :language",
                        ProductTranslation.class)
                .setParameter("product", product).setParameter("language", language)
                .getResultList().stream().findFirst().orElse(null);
    }

    private ProductInput.Text text(Product product, String language) {
        var item = translation(product, language);
        return item == null ? null : new ProductInput.Text(item.getTitle(), item.getShortDescription(),
                item.getDescription(), item.getSeoTitle(), item.getSeoDescription());
    }

    private void saveText(Product product, String language, ProductInput.Text input) {
        if (input == null) {
            return;
        }
        ProductTranslation item = translation(product, language);
        boolean isNew = item == null;
        if (isNew) {
            item = new ProductTranslation(product, persistence.require(Language.class, language));
        }
        item.update(input.title().strip(), input.shortDescription(), input.description(), input.seoTitle(), input.seoDescription());
        if (isNew) {
            em.persist(item);
        }
    }
}
