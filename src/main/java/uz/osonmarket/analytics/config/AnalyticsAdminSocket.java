package uz.osonmarket.analytics.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.websocket.*;
import jakarta.websocket.server.ServerContainer;
import jakarta.websocket.server.ServerEndpointConfig;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.ServletListenerRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import uz.osonmarket.auth.persistence.UserRepository;
import uz.osonmarket.recovery.RestoreGate;

@Configuration(proxyBeanMethods = false)
public class AnalyticsAdminSocket {

    // STAGE_3_18_6_17_C
    private static final java.util.concurrent.atomic.AtomicBoolean
        monitoringDirty =
            new java.util.concurrent.atomic.AtomicBoolean(false);

    public static void markMonitoringDirty() {
        monitoringDirty.set(true);
    }

    @org.springframework.scheduling.annotation.Scheduled(
        fixedDelay = 1000
    )
    public void publishMonitoringUpdates() {

        if (!monitoringDirty.getAndSet(false)) {
            return;
        }

        clients.forEach((session, client) -> {

            try {

                if (!valid(session, client)) {
                    return;
                }

                send(
                    session,
                    java.util.Map.of(
                        "type", "ANALYTICS_UPDATED"
                    )
                );

            } catch (Exception ex) {

                close(session);
            }
        });
    }


    private final Map<Session, Client> clients =
            new ConcurrentHashMap<>();

    private final JwtDecoder decoder;
    private final UserRepository users;
    private final ObjectMapper json;
    private final RestoreGate restoreGate;
    private final List<String> origins;

    public AnalyticsAdminSocket(
            JwtDecoder decoder,
            UserRepository users,
            ObjectMapper json,
            RestoreGate restoreGate,
            @Value("${app.cors-origin}") String origin,
            @Value("${app.local-frontend-origin}") String localOrigin) {

        this.decoder = decoder;
        this.users = users;
        this.json = json;
        this.restoreGate = restoreGate;
        this.origins = List.of(origin, localOrigin);
    }

    @Bean
    ServletListenerRegistrationBean<ServletContextListener>
            analyticsAdminSocketRegistration() {

        return new ServletListenerRegistrationBean<>(
                new ServletContextListener() {

            @Override
            public void contextInitialized(
                    ServletContextEvent event) {

                var container = (ServerContainer)
                        event.getServletContext().getAttribute(
                                ServerContainer.class.getName());

                if (container == null) {
                    throw new IllegalStateException(
                            "WebSocket container unavailable");
                }

                try {

                    container.addEndpoint(
                        ServerEndpointConfig.Builder
                            .create(
                                Connection.class,
                                "/ws/admin/analytics")
                            .configurator(
                                new ServerEndpointConfig.Configurator() {

                                @Override
                                public boolean checkOrigin(
                                        String origin) {

                                    return origin != null
                                            && origins.contains(origin);
                                }

                                @Override
                                public <T> T getEndpointInstance(
                                        Class<T> type) {

                                    return type.cast(new Connection());
                                }
                            })
                            .build());

                } catch (DeploymentException error) {

                    throw new IllegalStateException(
                            "Cannot register analytics WebSocket",
                            error);
                }
            }
        });
    }

    public final class Connection extends Endpoint {

        @Override
        public void onOpen(
                Session session,
                EndpointConfig config) {

            if (!restoreGate.isReady()) {
                close(session);
                return;
            }

            session.setMaxTextMessageBufferSize(8192);
            session.setMaxIdleTimeout(120_000);
            session.getAsyncRemote().setSendTimeout(5000);

            clients.put(
                session,
                new Client(
                    null,
                    null,
                    Instant.now().plusSeconds(10)));

            session.addMessageHandler(
                String.class,
                frame -> receive(session, frame));
        }

        @Override
        public void onClose(
                Session session,
                CloseReason reason) {

            clients.remove(session);
        }

        @Override
        public void onError(
                Session session,
                Throwable error) {

            close(session);
        }
    }

    private void receive(Session session, String frame) {

        var client = clients.get(session);

        if (client == null
                || !client.expiresAt().isAfter(Instant.now())) {

            close(session);
            return;
        }

        try {

            var input = json.readTree(frame);

            if (input == null || !input.isObject()) {
                close(session);
                return;
            }

            String type = input.path("type").asText();

            if (client.adminId() == null) {

                if (!"AUTH".equals(type)) {
                    close(session);
                    return;
                }

                String token =
                        input.path("accessToken").asText();

                var jwt = decoder.decode(token);

                UUID adminId =
                        UUID.fromString(jwt.getSubject());

                if (jwt.getExpiresAt() == null
                        || !isAdmin(adminId)) {

                    close(session);
                    return;
                }

                var authenticated = new Client(
                        adminId,
                        token,
                        jwt.getExpiresAt());

                if (clients.replace(
                        session, client, authenticated)) {

                    send(session, Map.of(
                        "type", "READY"));
                }

                return;
            }

            if (!valid(session, client)) return;

            if ("PING".equals(type)) {

                send(session, Map.of(
                    "type", "PONG"));

            } else {

                close(session);
            }

        } catch (Exception error) {

            close(session);
        }
    }

    private boolean isAdmin(UUID id) {

        return users.findById(id)
                .filter(user ->
                    "ADMIN".equals(user.getRole())
                    && "ACTIVE".equals(user.getStatus()))
                .isPresent();
    }

    private boolean valid(
            Session session,
            Client client) {

        try {

            if (!restoreGate.isReady()
                    || client.adminId() == null
                    || client.token() == null
                    || !client.expiresAt().isAfter(Instant.now())) {

                close(session);
                return false;
            }

            var jwt = decoder.decode(client.token());

            if (!client.adminId().equals(
                    UUID.fromString(jwt.getSubject()))
                    || !isAdmin(client.adminId())) {

                close(session);
                return false;
            }

            return clients.get(session) == client
                    && session.isOpen();

        } catch (RuntimeException error) {

            close(session);
            return false;
        }
    }

    @Scheduled(fixedDelay = 5000)
    public void closeExpiredAnalyticsConnections() {

        clients.forEach((session, client) -> {

            if (!client.expiresAt().isAfter(Instant.now())) {

                close(session);

            } else if (client.adminId() != null) {

                valid(session, client);
            }
        });
    }

    private void send(Session session, Object payload) {

        try {

            if (!session.isOpen()) {
                close(session);
                return;
            }

            session.getAsyncRemote().sendText(
                json.writeValueAsString(payload),
                result -> {
                    if (!result.isOK()) close(session);
                });

        } catch (Exception error) {

            close(session);
        }
    }

    private void close(Session session) {

        clients.remove(session);

        try {

            if (session.isOpen()) {

                session.close(new CloseReason(
                    CloseReason.CloseCodes.VIOLATED_POLICY,
                    "Reconnect with a valid admin session"));
            }

        } catch (IOException | IllegalStateException ignored) {
            // Connection already closed.
        }
    }

    private record Client(
            UUID adminId,
            String token,
            Instant expiresAt) {}
}