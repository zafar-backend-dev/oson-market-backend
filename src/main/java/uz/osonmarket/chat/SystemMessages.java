package uz.osonmarket.chat;

import jakarta.validation.constraints.NotBlank;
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
    private final ApplicationEventPublisher events;

    public SystemMessages(JdbcTemplate db, ApplicationEventPublisher events) {
        this.db = db;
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

    public List<Message> list(UUID owner, long before, boolean russian) {
        return db.query("""
                SELECT id, title_uz,title_ru,body_uz,body_ru,created_at,read_at FROM system_messages
                WHERE recipient_id=? AND id<? ORDER BY id DESC LIMIT 30
                """, (row, index) -> new Message(Long.toString(row.getLong("id")),
                row.getString(russian ? "title_ru" : "title_uz"), row.getString(russian ? "body_ru" : "body_uz"),
                row.getObject("created_at", OffsetDateTime.class), row.getObject("read_at", OffsetDateTime.class)),
                owner, before);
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

    public record Message(String id, String title, String body, OffsetDateTime createdAt, OffsetDateTime readAt) {}
    public record Changed(UUID owner, List<UUID> pushRecipients) {}
    public record Content(@NotBlank @Size(max=160) String titleUz, @NotBlank @Size(max=160) String titleRu,
                          @NotBlank @Size(max=4000) String bodyUz, @NotBlank @Size(max=4000) String bodyRu) {}
}
