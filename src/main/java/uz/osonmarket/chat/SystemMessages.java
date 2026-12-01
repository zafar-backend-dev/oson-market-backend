package uz.osonmarket.chat;

import jakarta.persistence.EntityManager;
import jakarta.validation.constraints.NotBlank;
import uz.osonmarket.catalog.customer.tree.CatalogTreeService;
import uz.osonmarket.domain.catalog.Product;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SystemMessages {
    private final JdbcTemplate db;
    private final EntityManager em;
    private final CatalogTreeService catalog;
    private final ApplicationEventPublisher events;

    public SystemMessages(JdbcTemplate db, ApplicationEventPublisher events, EntityManager em, CatalogTreeService catalog) {
        this.db = db;
        this.em = em;
        this.catalog = catalog;
        this.events = events;
    }

    @Transactional
    public int send(UUID recipient, Content content) {
        List<UUID> recipients = db.queryForList("""
                INSERT INTO system_messages (recipient_id,title_uz,title_ru,body_uz,body_ru)
                SELECT id, ?, ?, ?, ? FROM users
                WHERE role='USER' AND (CAST(? AS uuid) IS NULL OR id=?)
                RETURNING recipient_id
                """, UUID.class, content.titleUz().strip(), content.titleRu().strip(),
                content.bodyUz().strip(), content.bodyRu().strip(), recipient, recipient);
        if (!recipients.isEmpty()) events.publishEvent(new Changed(recipient, recipients));
        return recipients.size();
    }

    @Transactional
    public void sendSocial(UUID owner, Content content, String key, UUID product, UUID comment) {
        int count = db.update("""
                INSERT INTO system_messages(recipient_id,title_uz,title_ru,body_uz,body_ru,
                    social_event_key,social_product_id,social_comment_id)
                SELECT id,?,?,?,?,?,?,? FROM users WHERE id=? AND role='USER'
                ON CONFLICT (recipient_id,social_event_key) WHERE social_event_key IS NOT NULL DO NOTHING
                """, content.titleUz(), content.titleRu(), content.bodyUz(), content.bodyRu(), key, product, comment, owner);
        if (count > 0) events.publishEvent(new Changed(owner, List.of(owner)));
    }

    public List<Message> list(UUID owner, long before, boolean russian) {
        return db.query("""
                SELECT id, title_uz,title_ru,body_uz,body_ru,created_at,read_at,social_comment_id FROM system_messages
                WHERE recipient_id=? AND id<? ORDER BY id DESC LIMIT 30
                """, (row, index) -> new Message(Long.toString(row.getLong("id")),
                row.getString(russian ? "title_ru" : "title_uz"), row.getString(russian ? "body_ru" : "body_uz"),
                row.getObject("created_at", OffsetDateTime.class), row.getObject("read_at", OffsetDateTime.class), row.getObject("social_comment_id") != null),
                owner, before);
    }

    @Transactional(readOnly = true)
    public String target(UUID owner, long id) {
        var productId = db.query("""
                WITH RECURSIVE thread AS (
                    SELECT c.id,c.parent_id,c.author_id,c.deleted_at,c.product_id
                    FROM system_messages m JOIN product_comments c ON c.id = m.social_comment_id
                    WHERE m.id=? AND m.recipient_id=? AND c.product_id=m.social_product_id
                    UNION
                    SELECT p.id,p.parent_id,p.author_id,p.deleted_at,p.product_id
                    FROM product_comments p JOIN thread t ON p.id=t.parent_id AND p.product_id=t.product_id
                )
                SELECT product_id FROM thread
                WHERE EXISTS (SELECT 1 FROM thread WHERE parent_id IS NULL)
                  AND NOT EXISTS (
                    SELECT 1 FROM thread t WHERE t.deleted_at IS NOT NULL OR t.author_id IS NULL
                    OR EXISTS (SELECT 1 FROM personal_user_blocks b
                        WHERE (b.blocker_id=? AND b.blocked_id=t.author_id)
                           OR (b.blocker_id=t.author_id AND b.blocked_id=?)))
                LIMIT 1
                """, rs -> rs.next() ? rs.getObject(1, UUID.class) : null, id, owner, owner, owner);
        var product = productId == null ? null : em.find(Product.class, productId);
        return product == null || !catalog.visible(product) ? null : "/products/" + productId + "#comments";
    }

    public long unread(UUID owner) {
        return db.queryForObject("SELECT count(*) FROM system_messages WHERE recipient_id=? AND read_at IS NULL",
                Long.class, owner);
    }

    @Transactional
    public void read(UUID owner, long id) {
        if (db.update("UPDATE system_messages SET read_at=now() WHERE recipient_id=? AND id=? AND read_at IS NULL",
                owner, id) != 0) events.publishEvent(new Changed(owner, List.of()));
    }

    public record Message(String id, String title, String body, OffsetDateTime createdAt, OffsetDateTime readAt, boolean hasTarget) {}
    public record Changed(UUID owner, List<UUID> pushRecipients) {}
    public record Content(@NotBlank @Size(max=160) String titleUz, @NotBlank @Size(max=160) String titleRu,
                          @NotBlank @Size(max=4000) String bodyUz, @NotBlank @Size(max=4000) String bodyRu) {}
}
