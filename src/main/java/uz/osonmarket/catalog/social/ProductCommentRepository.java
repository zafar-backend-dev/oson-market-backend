package uz.osonmarket.catalog.social;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

interface ProductCommentRepository extends JpaRepository<ProductComment, UUID> {
    long countByProductIdAndDeletedAtIsNull(UUID product);

    String THREAD = """
            WITH RECURSIVE visible(id, parent_id) AS (
                SELECT c.id, c.parent_id FROM product_comments c
                WHERE c.product_id = :product AND c.deleted_at IS NULL AND c.author_id IS NOT NULL
                  AND NOT EXISTS (SELECT 1 FROM personal_user_blocks b
                                  WHERE b.blocker_id = CAST(:viewer AS uuid) AND b.blocked_id = c.author_id)
                UNION
                SELECT p.id, p.parent_id FROM visible v
                JOIN product_comments p ON p.id = v.parent_id AND p.product_id = :product
            )
            """;
    String THREAD_LEVEL = """
             FROM visible v JOIN product_comments c ON c.id = v.id
             WHERE c.parent_id IS NOT DISTINCT FROM CAST(:parent AS uuid)
            """;

    @Query(value = THREAD + "SELECT c.*" + THREAD_LEVEL + " ORDER BY c.created_at, c.id",
            countQuery = THREAD + "SELECT count(*)" + THREAD_LEVEL, nativeQuery = true)
    Page<ProductComment> visibleThread(UUID product, UUID parent, UUID viewer, Pageable page);

    @Query(value = THREAD + "SELECT count(*)" + THREAD_LEVEL, nativeQuery = true)
    long threadReplyCount(UUID product, UUID parent, UUID viewer);

    @Query(value = "SELECT EXISTS (SELECT 1 FROM personal_user_blocks WHERE blocker_id = :viewer AND blocked_id = :author)",
            nativeQuery = true)
    boolean isHiddenAuthor(UUID viewer, UUID author);

    @Query("""
            select count(c) from ProductComment c
            where c.product.id = :product and c.deletedAt is null
              and not exists (select b.id from PersonalUserBlock b where b.blockerId = :viewer and b.blockedId = c.author.id)
            """)
    long visibleCommentCount(UUID product, UUID viewer);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ProductComment c where c.id = :id and c.product.id = :product")
    Optional<ProductComment> lock(@Param("id") UUID id, @Param("product") UUID product);
}
