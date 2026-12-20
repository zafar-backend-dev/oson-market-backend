package uz.osonmarket.order;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.*;
import java.io.IOException;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import uz.osonmarket.chat.ChatPushEvent;
import uz.osonmarket.chat.SystemMessages;

@Component
public class OrderFirebasePush {
    private static final URI TOKEN_URL = URI.create("https://oauth2.googleapis.com/token");
    private static final String SCOPE = "https://www.googleapis.com/auth/firebase.messaging";
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger(OrderFirebasePush.class);

    private final OrderPushDevices devices;
    private final ObjectMapper json;
    private final TaskExecutor executor;
    private final Account account;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private String accessToken;
    private Instant refreshAt = Instant.EPOCH;

    OrderFirebasePush(OrderPushDevices devices, ObjectMapper json,
                      @Qualifier("applicationTaskExecutor") TaskExecutor executor,
                      @Value("${app.push.credentials-file:}") String credentialsFile) {
        this.devices = devices;
        this.json = json;
        this.executor = executor;
        this.account = credentialsFile.isBlank() ? null : loadAccount(credentialsFile.strip());
    }

    @TransactionalEventListener
    public void publish(OrderOperationsService.OrderStatusEvent event) {
        enqueue(event.owner(), "oson_order_updates", event.notificationId().toString(),
                Map.of("orderId", event.orderId().toString(),
                        "notificationId", event.notificationId().toString(), "status", event.status().name()),
                language -> "ru".equals(language) ? "Статус вашего заказа обновился."
                        : "Buyurtmangiz holati yangilandi.");
    }

    @TransactionalEventListener
    public void publish(ChatPushEvent event) {
        String id = Long.toString(event.messageId());
        enqueue(event.recipientId(), "oson_chat_messages", "chat-" + id,
                Map.of("type", "CHAT_MESSAGE", "messageId", id),
                language -> "ru".equals(language) ? "Новое сообщение от администратора."
                        : "Admin sizga yangi xabar yubordi.");
    }

    @TransactionalEventListener
    public void publish(SystemMessages.Changed event) {
        if (account == null || event.pushRecipients().isEmpty()) return;
        try {
            executor.execute(() -> {
                for (UUID owner : event.pushRecipients()) {
                    deliver(owner, "oson_chat_messages", "system-messages",
                            Map.of("type", "SYSTEM_MESSAGE"),
                            language -> "ru".equals(language) ? "У вас новое системное сообщение."
                                    : "Sizga yangi tizim xabari yuborildi.");
                }
            });
        } catch (RuntimeException ex) {
            LOG.warn("System message push could not be queued ({})", ex.getClass().getSimpleName());
        }
    }

    private void enqueue(UUID owner, String channel, String tag, Map<String, String> data,
                         Function<String, String> body) {
        if (account == null) return;
        try {
            executor.execute(() -> deliver(owner, channel, tag, data, body));
        } catch (RuntimeException ex) {
            LOG.warn("Push delivery could not be queued ({})", ex.getClass().getSimpleName());
        }
    }

    private void deliver(UUID owner, String channel, String tag, Map<String, String> data,
                         Function<String, String> body) {
        try {
            for (var device : devices.find(owner)) {
                try {
                    send(device, channel, tag, data, body.apply(device.language));
                } catch (IOException | JOSEException ex) {
                    LOG.warn("Firebase push delivery failed for {} ({})", channel, ex.getClass().getSimpleName());
                }
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException ex) {
            LOG.warn("Firebase push processing failed for {} ({})", channel, ex.getClass().getSimpleName());
        }
    }

    private void send(OrderPushDevice device, String channel, String tag, Map<String, String> data, String body)
            throws IOException, InterruptedException, JOSEException {
        var payload = Map.of("message", Map.of(
                "token", device.token,
                "notification", Map.of("title", "Oson Market", "body", body),
                "data", data,
                "android", Map.of("priority", "HIGH", "notification", Map.of(
                        "channel_id", channel, "sound", "default", "tag", tag, "icon", "ic_stat_oson", "color", "#8039D8"))));
        var response = sendPayload(payload);
        if (response.statusCode() == 200) return;
        if (response.statusCode() == 404) {
            for (var detail : json.readTree(response.body()).path("error").path("details")) {
                if ("UNREGISTERED".equals(detail.path("errorCode").asText())) {
                    devices.remove(device.userId, device.token);
                    return;
                }
            }
        }
        LOG.warn("Firebase rejected push for {} with HTTP {}", channel, response.statusCode());
    }

    public int sendPromotion(UUID id, String target, String title, String body, String titleRu, String bodyRu)
            throws IOException, InterruptedException, JOSEException {
        if (account == null) return 503;
        return sendPayload(Map.of("message", Map.of(
                "topic", "oson_android_promotions",
                "notification", Map.of("title", title, "body", body),
                "data", Map.of("type", "PROMOTION", "id", id.toString(), "target", target,
                        "titleRu", titleRu, "bodyRu", bodyRu),
                "android", Map.of("priority", "HIGH", "notification", Map.of(
                        "channel_id", "oson_promotions", "sound", "default", "tag", "promotion-" + id)))))
                .statusCode();
    }

    public int sendAndroidUpdate(int versionCode) throws IOException, InterruptedException, JOSEException {
        if (account == null) return 503;
        return sendPayload(Map.of("message", Map.of(
                "topic", "oson_android_promotions",
                "notification", Map.of("title", "Oson Market", "body", "Yangi versiya mavjud / Доступна новая версия"),
                "data", Map.of("type", "ANDROID_UPDATE", "versionCode", Integer.toString(versionCode)),
                "android", Map.of("priority", "HIGH", "notification", Map.of(
                        "channel_id", "oson_promotions", "sound", "default", "tag", "android-update-" + versionCode)))))
                .statusCode();
    }

    private HttpResponse<String> sendPayload(Map<String, ?> payload)
            throws IOException, InterruptedException, JOSEException {
        var request = HttpRequest.newBuilder(account.sendUrl()).timeout(Duration.ofSeconds(10))
                .header("Authorization", "Bearer " + token())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload))).build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private synchronized String token() throws IOException, InterruptedException, JOSEException {
        Instant now = Instant.now();
        if (now.isBefore(refreshAt)) return accessToken;
        var assertion = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), new JWTClaimsSet.Builder()
                .issuer(account.email()).audience(TOKEN_URL.toString()).claim("scope", SCOPE)
                .issueTime(Date.from(now)).expirationTime(Date.from(now.plusSeconds(3600))).build());
        assertion.sign(new RSASSASigner(account.key()));
        String form = "grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Ajwt-bearer&assertion="
                + URLEncoder.encode(assertion.serialize(), StandardCharsets.UTF_8);
        var request = HttpRequest.newBuilder(TOKEN_URL).timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)).build();
        var response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new IOException("Firebase OAuth HTTP " + response.statusCode());
        var result = json.readTree(response.body());
        accessToken = result.path("access_token").asText();
        if (accessToken.isBlank()) throw new IOException("Firebase OAuth did not return a token");
        refreshAt = now.plusSeconds(Math.max(0, result.path("expires_in").asLong() - 60));
        return accessToken;
    }

    private Account loadAccount(String credentialsFile) {
        try (var input = Files.newInputStream(Path.of(credentialsFile))) {
            var config = json.readTree(input);
            if (config == null || !config.isObject()) {
                throw new IllegalArgumentException("Invalid service account");
            }
            String project = config.path("project_id").asText();
            String email = config.path("client_email").asText();
            if (!"service_account".equals(config.path("type").asText())
                    || !project.matches("[a-z0-9-]+") || email.isBlank()
                    || config.path("private_key").asText().isBlank()) {
                throw new IllegalArgumentException("Invalid service account");
            }
            String pem = config.path("private_key").asText().replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", "").replaceAll("\\s", "");
            var spec = new PKCS8EncodedKeySpec(Base64.getDecoder().decode(pem));
            var key = (RSAPrivateKey) KeyFactory.getInstance("RSA").generatePrivate(spec);
            return new Account(email, key, URI.create("https://fcm.googleapis.com/v1/projects/" + project + "/messages:send"));
        } catch (NoSuchFileException ex) {
            LOG.warn("Firebase order push disabled: service account file is missing. Check the Render Secret Files entry and GOOGLE_APPLICATION_CREDENTIALS.");
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            LOG.warn("Firebase order push disabled: service account file is not valid JSON.");
        } catch (IOException | SecurityException ex) {
            LOG.warn("Firebase order push disabled: service account file could not be read ({}).", ex.getClass().getSimpleName());
        } catch (InvalidPathException ex) {
            LOG.warn("Firebase order push disabled: GOOGLE_APPLICATION_CREDENTIALS is not a valid file path.");
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            LOG.warn("Firebase order push disabled: use a Firebase service account JSON with a valid RSA private key.");
        }
        return null;
    }

    private record Account(String email, RSAPrivateKey key, URI sendUrl) {}
}
