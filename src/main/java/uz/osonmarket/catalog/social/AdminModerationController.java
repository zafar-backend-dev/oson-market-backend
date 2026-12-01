package uz.osonmarket.catalog.social;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.chat.SystemMessages;

@RestController
@RequestMapping("/api/admin/moderation/reports")
public class AdminModerationController {
    private static final String FILTER = """
            FROM moderation_reports r
            LEFT JOIN users reporter ON reporter.id = r.reporter_id
            LEFT JOIN users target ON target.id = r.reported_user_id
            LEFT JOIN user_profiles reporter_profile ON reporter_profile.user_id = reporter.id
            LEFT JOIN user_profiles target_profile ON target_profile.user_id = target.id
            LEFT JOIN product_comments c ON c.id = r.comment_id
            LEFT JOIN products p ON p.id = c.product_id
            LEFT JOIN product_translations uz ON uz.product_id = p.id AND uz.language_code = 'uz'
            LEFT JOIN product_translations ru ON ru.product_id = p.id AND ru.language_code = 'ru'
            WHERE (:status = '' OR r.status = :status) AND (:kind = '' OR r.kind = :kind)
            AND (:q = '' OR strpos(lower(concat_ws(' ', reporter.username, target.username, reporter.email, target.email,
                reporter_profile.first_name, reporter_profile.last_name, target_profile.first_name, target_profile.last_name,
                uz.title, ru.title, p.slug, c.body, r.reason, r.details, r.decision_reason)), lower(:q)) > 0)
            """;

    private final NamedParameterJdbcTemplate db;

    private final SystemMessages messages;
    private final SocialChatNotices notices;

    public AdminModerationController(NamedParameterJdbcTemplate db, SystemMessages messages, SocialChatNotices notices) {
        this.messages = messages;
        this.notices = notices;
        this.db = db;
    }

    @GetMapping
    @Transactional(readOnly = true, isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public ReportPage list(@RequestParam(defaultValue = "") @Size(max = 200) String q,
            @RequestParam(required = false) Status status, @RequestParam(required = false) Kind kind,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var args = new MapSqlParameterSource()
                .addValue("q", q.strip()).addValue("status", status == null ? "" : status.name())
                .addValue("kind", kind == null ? "" : kind.name())
                .addValue("offset", (long) page * size).addValue("size", size);
        long total = db.queryForObject("SELECT count(*) " + FILTER, args, Long.class);
        var rows = db.query("""
                SELECT r.id, r.kind, r.reporter_id, COALESCE(NULLIF(trim(concat_ws(' ', reporter_profile.first_name, reporter_profile.last_name)), ''), NULLIF(reporter.email, ''), NULLIF(reporter.username, '')) AS reporter, r.reported_user_id,
                       COALESCE(NULLIF(trim(concat_ws(' ', target_profile.first_name, target_profile.last_name)), ''), NULLIF(target.email, ''), NULLIF(target.username, '')) AS target, target.role AS target_role, target.status AS target_status,
                       r.comment_id, p.slug, uz.title AS title_uz, ru.title AS title_ru,
                       c.body, r.reason, r.details, r.created_at, r.status, r.decision_reason, r.decision_reason_ru
                """ + FILTER + " ORDER BY r.created_at DESC, r.kind, r.id DESC LIMIT :size OFFSET :offset",
                args, (row, index) -> new Report(Long.toString(row.getLong("id")), row.getString("kind"),
                        row.getObject("reporter_id", UUID.class), row.getString("reporter"), row.getObject("reported_user_id", UUID.class),
                        row.getString("target"), row.getString("target_role"), row.getString("target_status"),
                        row.getObject("comment_id", UUID.class), row.getString("slug"), row.getString("title_uz"), row.getString("title_ru"),
                        row.getString("body"), row.getString("reason"), row.getString("details"),
                        row.getObject("created_at", OffsetDateTime.class), row.getString("status"),
                        row.getString("decision_reason"), row.getString("decision_reason_ru")));
        return new ReportPage(rows, total);
    }

    @GetMapping("/counts")
    public Map<String, Long> counts() {
        var counts = new java.util.LinkedHashMap<String, Long>();
        for (var status : Status.values()) counts.put(status.name(), 0L);
        db.query("SELECT status, count(*) FROM moderation_reports GROUP BY status", Map.of(),
                (org.springframework.jdbc.core.RowCallbackHandler) row -> counts.put(row.getString(1), row.getLong(2)));
        return counts;
    }

    @GetMapping("/new-count")
    public Map<String, Long> newCount() {
        return Map.of("count", db.queryForObject(
                "SELECT count(*) FROM moderation_reports WHERE status = 'NEW'", Map.of(), Long.class));
    }

    @PatchMapping("/{kind}/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void decide(@PathVariable Kind kind, @PathVariable @Positive long id, @Valid @RequestBody Decision input) {
        boolean resolved = input.status() == Status.RESOLVED;
        boolean finished = resolved || input.status() == Status.REJECTED;
        if (finished && (input.reasonRu() == null || input.reasonRu().isBlank())) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "request.invalid");
        }
        String table = kind == Kind.COMMENT ? "product_comment_reports" : "product_user_reports";
        String source = kind == Kind.COMMENT ? "comment_id" : "source_comment_id";
        var previous = db.query("SELECT r.status, r.reporter_id, c.product_id, c.id FROM " + table +
                        " r LEFT JOIN product_comments c ON c.id = r." + source + " WHERE r.id = :id FOR UPDATE OF r",
                Map.of("id", id), (r, n) -> new Review(r.getString(1), r.getObject(2, UUID.class), r.getObject(3, UUID.class), r.getObject(4, UUID.class)));
        if (previous.isEmpty()) throw new AuthException(HttpStatus.NOT_FOUND, "social.report.notFound");
        db.update("UPDATE " + table + " SET status = :status, decision_reason = :reason, decision_reason_ru = :ru WHERE id = :id",
                new MapSqlParameterSource().addValue("status", input.status().name()).addValue("id", id)
                        .addValue("reason", input.reason().strip())
                        .addValue("ru", input.reasonRu() == null ? null : input.reasonRu().strip()));
        var report = previous.get(0);
        if (input.status() != Status.NEW && !report.status().equals(input.status().name())) {
            notices.report(report.reporter(), report.product(), report.comment(), kind == Kind.USER, id, input.status().name());
        }
    }

    @PostMapping("/comments/{commentId}/remove")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void removeComment(@PathVariable UUID commentId, @Valid @RequestBody Removal input) {
        var params = Map.of("id", commentId);
        var comments = db.query("""
                WITH removed AS (
                    UPDATE product_comments SET deleted_at=now(), body=CASE
                        WHEN EXISTS (SELECT 1 FROM product_comment_reports WHERE comment_id=:id)
                          OR EXISTS (SELECT 1 FROM product_user_reports WHERE source_comment_id=:id)
                        THEN body ELSE '' END
                    WHERE id=:id AND deleted_at IS NULL AND author_id IS NOT NULL
                    RETURNING author_id, product_id
                )
                SELECT removed.author_id, COALESCE(uz.title, ru.title, p.slug) AS title_uz,
                       COALESCE(ru.title, uz.title, p.slug) AS title_ru
                FROM removed
                JOIN products p ON p.id=removed.product_id
                LEFT JOIN product_translations uz ON uz.product_id=p.id AND uz.language_code='uz'
                LEFT JOIN product_translations ru ON ru.product_id=p.id AND ru.language_code='ru'
                """, params, (r, n) -> new Removed(r.getObject(1, UUID.class), r.getString(2), r.getString(3)));
        if (comments.isEmpty()) throw new AuthException(HttpStatus.NOT_FOUND, "social.comment.notFound");
        var comment = comments.get(0);
        db.update("DELETE FROM product_comment_likes WHERE comment_id=:id", params);
        messages.send(comment.author(), new SystemMessages.Content(
                "Izohingiz o‘chirildi", "Ваш комментарий удалён",
                "Mahsulot: " + comment.titleUz() + "\nAmal: izoh o‘chirildi.\nSabab: " + input.reason().strip(),
                "Товар: " + comment.titleRu() + "\nДействие: комментарий удалён.\nПричина: " + input.reasonRu().strip()));
    }

    private record Removed(UUID author, String titleUz, String titleRu) {}
    private record Review(String status, UUID reporter, UUID product, UUID comment) {}
    public record Removal(@NotBlank @Size(max = 1000) String reason, @NotBlank @Size(max = 1000) String reasonRu) {}

    public enum Kind { COMMENT, USER }
    public enum Status { NEW, IN_REVIEW, RESOLVED, REJECTED }
    public record Decision(@NotNull Status status, @NotBlank @Size(max = 1000) String reason, @Size(max = 1000) String reasonRu) {}
    public record Report(String id, String kind, UUID reporterId, String reporter, UUID targetId, String target,
            String targetRole, String targetStatus, UUID commentId, String slug, String titleUz, String titleRu, String body,
            String reason, String details, OffsetDateTime createdAt, String status, String decisionReason, String decisionReasonRu) {}
    public record ReportPage(List<Report> rows, long total) {}
}
