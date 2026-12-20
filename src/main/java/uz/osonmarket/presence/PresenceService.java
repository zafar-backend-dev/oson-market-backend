package uz.osonmarket.presence;

import java.time.Instant;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class PresenceService {

    private final JdbcTemplate db;

    public PresenceService(JdbcTemplate db) {
        this.db = db;
    }

    public record DevicePresence(
            String channel,
            String menu,
            Instant lastSeenAt
    ) {}

    public record Presence(
            boolean online,
            Instant lastSeenAt,
            String lastMenu,
            String lastChannel,
            java.util.List<DevicePresence> devices
    ) {
        public Presence(boolean online, Instant lastSeenAt) {
            this(
                online,
                lastSeenAt,
                null,
                null,
                java.util.List.of()
            );
        }
    }

    private static final java.util.Set<String> ALLOWED_MENUS =
        java.util.Set.of(
            "HOME",
            "CATEGORIES",
            "PRODUCTS",
            "PRODUCT_DETAIL",
            "FAVORITES",
            "CART",
            "CHECKOUT",
            "PAYMENT",
            "ORDERS",
            "ORDER_DETAIL",
            "CHAT",
            "PROFILE",
            "SETTINGS",
            "NOTIFICATIONS",
            "ABOUT",
            "SEARCH",
            "OTHER"
        );

    @Transactional
    public void heartbeat(
            UUID userId,
            UUID sessionId,
            UUID clientId,
            String channel,
            String menu
    ) {
        if (menu != null && !ALLOWED_MENUS.contains(menu)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        if (!"WEB".equals(channel) && !"APP".equals(channel)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        db.update("""
            INSERT INTO public.user_presence_sessions
                (user_id, session_id, client_id, channel,
                 last_seen_at, active, current_menu)
            VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP, TRUE, ?)
            ON CONFLICT (user_id, session_id, client_id)
            DO UPDATE SET
                last_seen_at = CURRENT_TIMESTAMP,
                channel = EXCLUDED.channel,
                current_menu = COALESCE(
                    EXCLUDED.current_menu,
                    user_presence_sessions.current_menu
                ),
                active = TRUE
            """, userId, sessionId, clientId, channel, menu);

        db.update("""
            INSERT INTO public.user_presence_history
                (user_id, last_seen_at, last_menu, last_channel)
            VALUES (?, CURRENT_TIMESTAMP, ?, ?)
            ON CONFLICT (user_id)
            DO UPDATE SET
                last_seen_at = EXCLUDED.last_seen_at,
                last_menu = COALESCE(
                    EXCLUDED.last_menu,
                    user_presence_history.last_menu
                ),
                last_channel = CASE
                    WHEN EXCLUDED.last_menu IS NOT NULL
                    THEN EXCLUDED.last_channel
                    ELSE user_presence_history.last_channel
                END
            WHERE EXCLUDED.last_seen_at >=
                  user_presence_history.last_seen_at
            """, userId, menu, channel);
    }

    @Transactional
    public void offline(
            UUID userId,
            UUID sessionId,
            UUID clientId
    ) {
        db.update("""
            UPDATE public.user_presence_sessions
            SET active = FALSE
            WHERE user_id = ?
              AND session_id = ?
              AND client_id = ?
            """, userId, sessionId, clientId);
    }

    @Transactional(readOnly = true)
    public Presence status(UUID userId) {

        Boolean online = db.queryForObject("""
            SELECT EXISTS (
                SELECT 1
                FROM public.user_presence_sessions p
                JOIN public.refresh_tokens r
                  ON r.id = p.session_id
                 AND r.user_id = p.user_id
                JOIN public.users u ON u.id = p.user_id
                WHERE p.user_id = ?
                  AND p.active = TRUE
                  AND p.last_seen_at >
                      CURRENT_TIMESTAMP - INTERVAL '45 seconds'
                  AND r.revoked_at IS NULL
                  AND r.expires_at > CURRENT_TIMESTAMP
                  AND u.status = 'ACTIVE'
            )
            """, Boolean.class, userId);

        Instant lastSeen = db.query("""
            SELECT last_seen_at
            FROM public.user_presence_history
            WHERE user_id = ?
            """, rs -> rs.next()
                ? rs.getTimestamp("last_seen_at").toInstant()
                : null, userId);

        var history = db.query("""
            SELECT last_menu, last_channel
            FROM public.user_presence_history
            WHERE user_id = ?
            """, (rs, rowNum) -> new String[] {
                rs.getString("last_menu"),
                rs.getString("last_channel")
            }, userId);

        String lastMenu = history.isEmpty()
            ? null : history.get(0)[0];

        String lastChannel = history.isEmpty()
            ? null : history.get(0)[1];

        var devices = db.query("""
            SELECT p.channel, p.current_menu, p.last_seen_at
            FROM public.user_presence_sessions p
            JOIN public.refresh_tokens r
              ON r.id = p.session_id
             AND r.user_id = p.user_id
            JOIN public.users u
              ON u.id = p.user_id
            WHERE p.user_id = ?
              AND p.active = TRUE
              AND p.last_seen_at >
                  CURRENT_TIMESTAMP - INTERVAL '45 seconds'
              AND r.revoked_at IS NULL
              AND r.expires_at > CURRENT_TIMESTAMP
              AND u.status = 'ACTIVE'
            ORDER BY p.last_seen_at DESC
            """, (rs, rowNum) -> new DevicePresence(
                rs.getString("channel"),
                rs.getString("current_menu"),
                rs.getTimestamp("last_seen_at").toInstant()
            ), userId);

        return new Presence(
            !devices.isEmpty(),
            lastSeen,
            lastMenu,
            lastChannel,
            devices
        );
    }

    @Transactional(readOnly = true)
    public Presence adminStatus() {

        Boolean online = db.queryForObject("""
            SELECT EXISTS (
                SELECT 1
                FROM public.user_presence_sessions p
                JOIN public.users u
                  ON u.id = p.user_id
                JOIN public.refresh_tokens r
                  ON r.id = p.session_id
                 AND r.user_id = p.user_id
                WHERE u.role = 'ADMIN'
                  AND u.status = 'ACTIVE'
                  AND p.active = TRUE
                  AND p.last_seen_at >
                      CURRENT_TIMESTAMP - INTERVAL '45 seconds'
                  AND r.revoked_at IS NULL
                  AND r.expires_at > CURRENT_TIMESTAMP
            )
            """, Boolean.class);

        Instant lastSeen = db.query("""
            SELECT MAX(h.last_seen_at) AS last_seen_at
            FROM public.user_presence_history h
            JOIN public.users u ON u.id = h.user_id
            WHERE u.role = 'ADMIN'
              AND u.status = 'ACTIVE'
            """, rs -> {
                if (!rs.next()) return null;

                var value = rs.getTimestamp("last_seen_at");

                return value == null
                    ? null
                    : value.toInstant();
            });

        return new Presence(
            Boolean.TRUE.equals(online),
            lastSeen
        );
    }

    @Scheduled(fixedDelay = 3600000)
    public void cleanup() {
        db.update("""
            DELETE FROM public.user_presence_sessions
            WHERE last_seen_at <
                CURRENT_TIMESTAMP - INTERVAL '24 hours'
            """);
    }
}