package uz.osonmarket.catalog.social;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.*;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.auth.persistence.AuthLocks;
import uz.osonmarket.catalog.customer.tree.CatalogTreeService;
import uz.osonmarket.domain.catalog.Product;
import uz.osonmarket.domain.identity.User;
import uz.osonmarket.domain.identity.UserProfile;
import uz.osonmarket.profile.LegalTermsAcceptance;
import uz.osonmarket.profile.ProfileService;

@Service
public class ProductSocialService {
    private static final int REPORTS_PER_MINUTE = 5;

    private final EntityManager em;
    private final JdbcTemplate db;
    private final AuthLocks locks;
    private final LegalTermsAcceptance terms;
    private final SocialChatNotices notices;
    private final ProfileService profiles;
    private final CatalogTreeService catalog;
    private final ProductCommentRepository comments;
    private final ProductLikeRepository productLikes;
    private final ProductCommentLikeRepository commentLikes;

    ProductSocialService(EntityManager em, CatalogTreeService catalog, ProductCommentRepository comments,
                         ProductLikeRepository productLikes, ProductCommentLikeRepository commentLikes, ProfileService profiles, JdbcTemplate db, AuthLocks locks, LegalTermsAcceptance terms, SocialChatNotices notices) {
        this.terms = terms;
        this.notices = notices;
        this.em = em;
        this.db = db;
        this.locks = locks;
        this.profiles = profiles;
        this.catalog = catalog;
        this.comments = comments;
        this.productLikes = productLikes;
        this.commentLikes = commentLikes;
    }

    @Transactional(readOnly = true)
    public Summary summary(UUID productId, UUID viewer) {
        requireProduct(productId, LockModeType.NONE);
        return new Summary(productLikes.countByProductId(productId),
                viewer != null && productLikes.findByProductIdAndUserId(productId, viewer).isPresent(),
                viewer == null ? comments.countByProductIdAndDeletedAtIsNull(productId) : comments.visibleCommentCount(productId, viewer));
    }

    @Transactional(readOnly = true)
    public PagedModel<CommentView> list(UUID productId, UUID parentId, UUID viewer, Pageable pageable) {
        requireProduct(productId, LockModeType.NONE);
        var page = PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), 50));
        if (parentId != null) {
            var parent = em.find(ProductComment.class, parentId);
            if (parent == null || !productId.equals(parent.product.getId())) throw commentMissing();
        }
        return new PagedModel<>(comments.visibleThread(productId, parentId, viewer, page)
                .map(comment -> view(comment, viewer)));
    }

    @Transactional
    public CommentView create(UUID productId, UUID parentId, UUID actor, String body) {
        terms.requireAccepted(actor);
        var product = requireProduct(productId, LockModeType.NONE);
        var comment = new ProductComment();
        comment.product = product;
        comment.parent = parentId == null ? null : liveComment(productId, parentId);
        if (comment.parent != null && comment.parent.author != null) {
            UUID author = comment.parent.author.getId();
            if (!actor.equals(author)) {
                lockBlockPair(actor, author);
                if (replyRestricted(actor, author)) {
                    throw new AuthException(HttpStatus.FORBIDDEN, "social.reply.restricted");
                }
            }
        }
        if (parentId != null) {
            locks.lock("reply:" + parentId + ":" + actor);
            var recent = em.createQuery("""
                    SELECT c FROM ProductComment c WHERE c.parent.id = :parent AND c.author.id = :author
                    AND c.deletedAt IS NULL AND c.body = :body AND c.createdAt >= :since ORDER BY c.createdAt DESC
                    """, ProductComment.class).setParameter("parent", parentId).setParameter("author", actor)
                    .setParameter("body", body.strip()).setParameter("since", Instant.now().minusSeconds(15))
                    .setMaxResults(1).getResultList();
            if (!recent.isEmpty()) return view(recent.get(0), actor);
        }
        comment.author = em.getReference(User.class, actor);
        comment.body = body.strip();
        comment.createdAt = Instant.now();
        comments.save(comment);
        if (comment.parent != null && comment.parent.author != null && !actor.equals(comment.parent.author.getId())) {
            notices.reply(comment.parent.author.getId(), productId, comment.id);
        }
        return view(comment, actor);
    }

    @Transactional
    public CommentView edit(UUID productId, UUID commentId, UUID actor, String body) {
        terms.requireAccepted(actor);
        requireProduct(productId, LockModeType.NONE);
        var comment = liveComment(productId, commentId);
        requireAuthor(comment, actor);
        if (!comment.body.equals(body.strip())) {
            comment.body = body.strip();
            comment.editedAt = Instant.now();
        }
        return view(comment, actor);
    }

    @Transactional
    public void delete(UUID productId, UUID commentId, UUID actor) {
        requireProduct(productId, LockModeType.NONE);
        var comment = comments.lock(commentId, productId).orElseThrow(ProductSocialService::commentMissing);
        requireAuthor(comment, actor);
        if (comment.deletedAt == null) {
            comment.deletedAt = Instant.now();
            boolean reported = Boolean.TRUE.equals(db.queryForObject("""
                    SELECT EXISTS (SELECT 1 FROM product_comment_reports WHERE comment_id = ?)
                        OR EXISTS (SELECT 1 FROM product_user_reports WHERE source_comment_id = ?)
                    """, Boolean.class, commentId, commentId));
            if (!reported) comment.body = "";
            commentLikes.deleteByCommentId(commentId);
        }
    }

    @Transactional
    public LikeView productReaction(UUID productId, UUID actor, boolean liked) {
        var product = requireProduct(productId, LockModeType.PESSIMISTIC_WRITE);
        var existing = productLikes.findByProductIdAndUserId(productId, actor);
        if (liked && existing.isEmpty()) {
            var reaction = new ProductLike();
            reaction.product = product;
            reaction.user = em.getReference(User.class, actor);
            productLikes.save(reaction);
        } else if (!liked) {
            existing.ifPresent(productLikes::delete);
        }
        return new LikeView(productLikes.countByProductId(productId), liked);
    }

    @Transactional
    public LikeView commentReaction(UUID productId, UUID commentId, UUID actor, boolean liked) {
        requireProduct(productId, LockModeType.NONE);
        var comment = liveComment(productId, commentId);
        var existing = commentLikes.findByCommentIdAndUserId(commentId, actor);
        if (liked && existing.isEmpty()) {
            var reaction = new ProductCommentLike();
            reaction.comment = comment;
            reaction.user = em.getReference(User.class, actor);
            commentLikes.save(reaction);
        } else if (!liked) {
            existing.ifPresent(commentLikes::delete);
        }
        return new LikeView(commentLikes.countByCommentId(commentId), liked);
    }

    @Transactional
    public void report(UUID productId, UUID commentId, UUID reporter, CommentReportReason reason, String details) {
        saveReport(productId, commentId, reporter, reason, details, false);
    }

    @Transactional
    public void reportAuthor(UUID productId, UUID commentId, UUID reporter, CommentReportReason reason, String details) {
        saveReport(productId, commentId, reporter, reason, details, true);
    }

    private void saveReport(UUID productId, UUID commentId, UUID reporter, CommentReportReason reason,
                            String details, boolean authorReport) {
        if (reporter == null) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "auth.unauthorized");
        }
        requireProduct(productId, LockModeType.NONE);
        locks.lock("product-comment-report:" + reporter);
        if (db.queryForList("SELECT id FROM users WHERE id = ? FOR KEY SHARE", UUID.class, reporter).isEmpty()) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "auth.unauthorized");
        }
        var comment = liveComment(productId, commentId);
        if (comment.author == null) throw commentMissing();
        UUID author = comment.author.getId();
        if (author.equals(reporter)) {
            throw new AuthException(HttpStatus.FORBIDDEN, "auth.forbidden");
        }

        String duplicateQuery = authorReport
                ? "SELECT EXISTS (SELECT 1 FROM product_user_reports WHERE reporter_id = ? AND reported_user_id = ?)"
                : "SELECT EXISTS (SELECT 1 FROM product_comment_reports WHERE reporter_id = ? AND comment_id = ?)";
        if (Boolean.TRUE.equals(db.queryForObject(duplicateQuery, Boolean.class, reporter, authorReport ? author : commentId))) {
            throw duplicateReport(authorReport);
        }
        Long recent = db.queryForObject("""
                SELECT (SELECT count(*) FROM product_comment_reports
                        WHERE reporter_id = ? AND created_at > statement_timestamp() - interval '1 minute')
                     + (SELECT count(*) FROM product_user_reports
                        WHERE reporter_id = ? AND created_at > statement_timestamp() - interval '1 minute')
                """, Long.class, reporter, reporter);
        if (recent != null && recent >= REPORTS_PER_MINUTE) {
            throw new AuthException(HttpStatus.TOO_MANY_REQUESTS, "social.report.rateLimit");
        }
        String note = details == null ? null : details.strip();
        String insert = authorReport ? """
                INSERT INTO product_user_reports (reporter_id, source_comment_id, reported_user_id, reason, details, created_at)
                VALUES (?, ?, ?, ?, ?, statement_timestamp())
                ON CONFLICT (reporter_id, reported_user_id) DO NOTHING RETURNING id
                """ : """
                INSERT INTO product_comment_reports (reporter_id, comment_id, reported_user_id, reason, details, created_at)
                VALUES (?, ?, ?, ?, ?, statement_timestamp())
                ON CONFLICT (reporter_id, comment_id) DO NOTHING RETURNING id
                """;
        var created = db.queryForList(insert, Long.class, reporter, commentId, author, reason.name(),
                note == null || note.isEmpty() ? null : note);
        if (created.isEmpty()) throw duplicateReport(authorReport);
        notices.report(reporter, productId, commentId, authorReport, created.get(0), "NEW");
    }

    @Transactional
    public void blockAuthor(UUID productId, UUID commentId, UUID viewer) {
        requireProduct(productId, LockModeType.NONE);
        var comment = liveComment(productId, commentId);
        if (comment.author == null) throw commentMissing();
        UUID author = comment.author.getId();
        var blocker = em.find(User.class, viewer);
        if (viewer.equals(author) || blocker == null || !"USER".equals(blocker.getRole())
                || !"USER".equals(comment.author.getRole())) {
            throw new AuthException(HttpStatus.FORBIDDEN, "auth.forbidden");
        }
        lockBlockPair(viewer, author);
        db.update("""
                INSERT INTO personal_user_blocks (id, blocker_id, blocked_id) VALUES (?, ?, ?)
                ON CONFLICT (blocker_id, blocked_id) DO NOTHING
                """, UUID.randomUUID(), viewer, author);
    }

    @Transactional(readOnly = true)
    public java.util.List<BlockedUser> blockedUsers(UUID viewer) {
        return db.query("""
                SELECT u.id, u.username, p.first_name, p.last_name, p.avatar_media_id, b.created_at
                FROM personal_user_blocks b JOIN users u ON u.id = b.blocked_id
                LEFT JOIN user_profiles p ON p.user_id = u.id
                WHERE b.blocker_id = ? ORDER BY b.created_at DESC NULLS LAST, u.id
                """, (row, index) -> {
            String firstName = safePublicName(row.getString("first_name"));
            String lastName = safePublicName(row.getString("last_name"));
            String username = safePublicName(row.getString("username"));
            var blockedAt = row.getTimestamp("created_at");
            return new BlockedUser(row.getObject("id", UUID.class), username, firstName, lastName,
                    row.getObject("avatar_media_id") != null, blockedAt == null ? null : blockedAt.toInstant());
        }, viewer);
    }

    @Transactional(readOnly = true)
    public byte[] blockedAvatar(UUID viewer, UUID author) {
        if (!comments.isHiddenAuthor(viewer, author)) throw commentMissing();
        return profiles.avatar(author);
    }

    @Transactional
    public void unblockUser(UUID viewer, UUID blocked) {
        lockBlockPair(viewer, blocked);
        db.update("DELETE FROM personal_user_blocks WHERE blocker_id = ? AND blocked_id = ?", viewer, blocked);
    }

    private void lockBlockPair(UUID first, UUID second) {
        String pair = first.compareTo(second) < 0 ? first + ":" + second : second + ":" + first;
        locks.lock("personal-user-block:" + pair);
    }

    private boolean replyRestricted(UUID viewer, UUID author) {
        return viewer != null && !viewer.equals(author) && Boolean.TRUE.equals(db.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM personal_user_blocks
                    WHERE (blocker_id = ? AND blocked_id = ?) OR (blocker_id = ? AND blocked_id = ?))
                """, Boolean.class, viewer, author, author, viewer));
    }

    public record BlockedUser(UUID id, String username, String firstName, String lastName,
                              boolean hasAvatar, Instant blockedAt) {}

    private static AuthException duplicateReport(boolean authorReport) {
        return new AuthException(HttpStatus.CONFLICT,
                authorReport ? "social.report.authorDuplicate" : "social.report.duplicate");
    }

    @Transactional(readOnly = true)
    public byte[] commentAvatar(UUID productId, UUID commentId) {
        requireProduct(productId, LockModeType.NONE);
        var comment = em.find(ProductComment.class, commentId);
        if (comment == null || comment.deletedAt != null || comment.author == null || !productId.equals(comment.product.getId())) {
            throw commentMissing();
        }
        return profiles.avatar(comment.author.getId());
    }

    private Product requireProduct(UUID id, LockModeType lock) {
        var product = em.find(Product.class, id, lock);
        if (product == null || !catalog.visible(product)) {
            throw new AuthException(HttpStatus.NOT_FOUND, "catalog.notFound");
        }
        return product;
    }

    private ProductComment liveComment(UUID productId, UUID id) {
        var comment = comments.lock(id, productId).orElseThrow(ProductSocialService::commentMissing);
        if (comment.deletedAt != null) throw commentMissing();
        return comment;
    }

    private static AuthException commentMissing() {
        return new AuthException(HttpStatus.NOT_FOUND, "social.comment.notFound");
    }

    private static void requireAuthor(ProductComment comment, UUID actor) {
        if (comment.author == null || !actor.equals(comment.author.getId())) throw new AuthException(HttpStatus.FORBIDDEN, "auth.forbidden");
    }

    private static String publicName(UserProfile profile, User author) {
        if (profile != null) {
            String first = safePublicName(profile.getFirstName());
            String last = safePublicName(profile.getLastName());
            String name = ((first == null ? "" : first) + " " + (last == null ? "" : last)).strip();
            if (!name.isEmpty()) return name;
        }
        return author == null ? null : safePublicName(author.getUsername());
    }

    private static String safePublicName(String value) {
        if (value == null) return null;
        String name = value.strip();
        if (name.isEmpty() || name.toLowerCase(java.util.Locale.ROOT).contains("google_")
                || name.contains("@") || name.matches("(?i).*[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}.*")) {
            return null;
        }
        return name;
    }

    private CommentView view(ProductComment comment, UUID viewer) {
        boolean deleted = comment.deletedAt != null || comment.author == null
                || (viewer != null && comments.isHiddenAuthor(viewer, comment.author.getId()));
        UUID parentId = comment.parent == null ? null : (UUID) em.getEntityManagerFactory()
                .getPersistenceUnitUtil().getIdentifier(comment.parent);
        var authorProfile = deleted ? null : em.find(UserProfile.class, comment.author.getId());
        String avatarUrl = authorProfile == null || authorProfile.getAvatarMedia() == null ? null
                : "/api/catalog/products/" + comment.product.getId() + "/comments/" + comment.id
                + "/avatar?v=" + authorProfile.getAvatarMedia().getId();
        return new CommentView(comment.id, parentId, deleted ? null : publicName(authorProfile, comment.author), avatarUrl,
                deleted ? null : safePublicName(comment.author.getUsername()),
                deleted ? null : comment.body, comment.createdAt, comment.editedAt,
                deleted, deleted ? 0 : commentLikes.countByCommentId(comment.id),
                !deleted && viewer != null && commentLikes.findByCommentIdAndUserId(comment.id, viewer).isPresent(),
                comments.threadReplyCount(comment.product.getId(), comment.id, viewer), !deleted && viewer != null && viewer.equals(comment.author.getId()),
                !deleted && replyRestricted(viewer, comment.author.getId()));
    }

    public record Summary(long likeCount, boolean likedByMe, long commentCount) {}
    public record LikeView(long likeCount, boolean likedByMe) {}
    public record CommentView(UUID id, UUID parentId, String authorUsername, String authorAvatarUrl,
                              String authorPublicUsername, String body, Instant createdAt,
                              Instant editedAt, boolean deleted, long likeCount, boolean likedByMe,
                              long replyCount, boolean ownedByMe, boolean replyRestricted) {}
}
