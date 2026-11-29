package uz.osonmarket.catalog.social;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

interface ProductCommentRepository extends JpaRepository<ProductComment, UUID> {
    @EntityGraph(attributePaths = "author")
    Page<ProductComment> findByProductIdAndParentIsNull(UUID product, Pageable page);

    @EntityGraph(attributePaths = "author")
    Page<ProductComment> findByProductIdAndParentId(UUID product, UUID parent, Pageable page);

    long countByProductIdAndDeletedAtIsNull(UUID product);
    long countByParentId(UUID parent);

    String VISIBLE = " not exists (select b.id from PersonalUserBlock b where b.blockerId = :viewer and b.blockedId = author.id)";

    @EntityGraph(attributePaths = "author")
    @Query("select c from ProductComment c left join c.author author where c.product.id = :product and c.parent is null and" + VISIBLE)
    Page<ProductComment> visibleRoots(UUID product, UUID viewer, Pageable page);

    @EntityGraph(attributePaths = "author")
    @Query("select c from ProductComment c left join c.author author where c.product.id = :product and c.parent.id = :parent and" + VISIBLE)
    Page<ProductComment> visibleReplies(UUID product, UUID parent, UUID viewer, Pageable page);

    @Query("select count(c) from ProductComment c left join c.author author where c.parent.id = :parent and" + VISIBLE)
    long visibleReplyCount(UUID parent, UUID viewer);

    @Query("select count(c) from ProductComment c left join c.author author where c.product.id = :product and c.deletedAt is null and" + VISIBLE)
    long visibleCommentCount(UUID product, UUID viewer);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ProductComment c where c.id = :id and c.product.id = :product")
    Optional<ProductComment> lock(@Param("id") UUID id, @Param("product") UUID product);
}
