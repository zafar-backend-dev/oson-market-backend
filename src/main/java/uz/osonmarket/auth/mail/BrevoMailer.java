package uz.osonmarket.auth.mail;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.auth.api.AuthMessages;

@Component
public class BrevoMailer {
    private static final Logger log = LoggerFactory.getLogger(BrevoMailer.class);
    private final RestClient client;
    private final String sender;
    private final String deletionSite;
    private final AuthMessages messages;
    private final AuthEmailTemplate authTemplate;

    public BrevoMailer(RestClient.Builder builder, AuthMessages messages, AuthEmailTemplate authTemplate,
                       @Value("${brevo.base-url}") String baseUrl,
                       @Value("${brevo.api-key}") String apiKey,
                       @Value("${brevo.sender-email}") String sender,
                       @Value("${app.account-deletion.public-origin:https://osonmarket24.uz}") String deletionOrigin) {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(5000);
        requestFactory.setReadTimeout(8000);
        this.client = builder.baseUrl(baseUrl).requestFactory(requestFactory)
                .defaultHeader("api-key", apiKey).build();
        this.messages = messages;
        this.authTemplate = authTemplate;
        this.sender = sender;
        var origin = java.net.URI.create(deletionOrigin);
        if (!"https".equalsIgnoreCase(origin.getScheme()) || origin.getHost() == null || origin.getUserInfo() != null
                || origin.getQuery() != null || origin.getFragment() != null
                || (!origin.getPath().isEmpty() && !"/".equals(origin.getPath()))) {
            throw new IllegalArgumentException("app.account-deletion.public-origin must be an HTTPS origin");
        }
        deletionSite = origin.toASCIIString().replaceAll("/$", "");
    }

    public void sendCode(String email, String purpose, String code, long ttlSeconds, Locale locale) {
        try {
            client.post().uri("/smtp/email").body(Map.of(
                    "sender", Map.of("email", sender, "name", "Oson Market"),
                    "to", List.of(Map.of("email", email)),
                    "subject", messages.text("mail." + purpose, locale),
                    "textContent", messages.text("mail.body", locale, code, ttlSeconds),
                    "htmlContent", authTemplate.render(purpose, code, ttlSeconds, locale)
            )).retrieve().toBodilessEntity();
        } catch (RestClientException failure) {
            if (failure instanceof RestClientResponseException response) {
                log.warn("Brevo verification email rejected: purpose={}, status={}", purpose, response.getStatusCode().value());
            } else {
                log.warn("Brevo verification email failed: purpose={}, error={}", purpose, failure.getClass().getSimpleName());
            }
            throw new AuthException(HttpStatus.SERVICE_UNAVAILABLE, "mail.unavailable");
        }
    }

    public void sendDeletionLink(String email, String name, String token, long remainingSeconds, Locale locale) {
        boolean ru = "ru".equals(locale.getLanguage());
        String subject = ru ? "Удаление аккаунта Oson Market" : "Oson Market hisobini o‘chirish";
        String action = ru ? "Продолжить удаление аккаунта" : "Hisobni o‘chirishni davom ettirish";
        String greeting = (ru ? "Здравствуйте, " : "Assalomu alaykum, ") + name + "!";
        String intro = ru
                ? "Мы получили запрос на удаление вашего аккаунта. Откройте страницу, чтобы ознакомиться с условиями и подтвердить решение."
                : "Hisobingizni o‘chirish so‘rovi olindi. Shartlar bilan tanishish va qaroringizni tasdiqlash uchun sahifani oching.";
        long minutes = (remainingSeconds + 59) / 60;
        String expiry = ru ? "Ссылка действует ещё до " + minutes + " мин."
                : "Havola yana ko‘pi bilan " + minutes + " daqiqa amal qiladi.";
        String safety = ru ? "Если вы не запрашивали удаление, не открывайте ссылку и проигнорируйте письмо."
                : "Agar so‘rovni siz yubormagan bo‘lsangiz, havolani ochmang va xatni e’tiborsiz qoldiring.";
        String website = "https://osonmarket24.uz";
        String link = deletionSite + "/delete-account#token=" + token;
        String html = """
                <!doctype html><html lang="%s"><head><meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1"></head>
                <body style="margin:0;background:#f1f5f3;color:#142922;font:16px Arial,sans-serif">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0">
                <tr><td align="center" style="padding:24px 12px">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0"
                  style="max-width:520px;background:white;border:1px solid #dce8e0;border-radius:16px">
                <tr><td style="background:#eaf7ef;padding:24px;text-align:center;border-radius:16px 16px 0 0">
                <img src="https://api.osonmarket24.uz/api/site/logo" alt="Oson Market" width="150" style="height:auto">
                </td></tr><tr><td style="padding:24px;line-height:1.55">
                <h1 style="margin:0 0 16px;color:#145632;font-size:24px">%s</h1>
                <p>%s</p><p>%s</p>
                <p style="margin:24px 0"><a href="%s" style="display:inline-block;background:#166534;color:white;
                  border-radius:8px;padding:13px 18px;font-weight:bold;text-decoration:none">%s</a></p>
                <p>%s</p><p style="color:#475569">%s</p>
                <p><a href="%s" style="color:#166534">osonmarket24.uz</a></p>
                </td></tr></table></td></tr></table></body></html>
                """.formatted(ru ? "ru" : "uz", subject, org.springframework.web.util.HtmlUtils.htmlEscape(greeting),
                intro, link, action, expiry, safety, website);
        client.post().uri("/smtp/email").body(Map.of(
                "sender", Map.of("email", sender, "name", "Oson Market"),
                "to", List.of(Map.of("email", email)),
                "subject", subject,
                "textContent", greeting + "\n\n" + intro + "\n" + link + "\n" + expiry + "\n" + safety + "\n" + website,
                "htmlContent", html
        )).retrieve().toBodilessEntity();
    }

    public void sendHtml(String email, String subject, String html, UUID deliveryId) {
        client.post().uri("/smtp/email").body(Map.of(
                "sender", Map.of("email", sender, "name", "Oson Market"),
                "to", List.of(Map.of("email", email)),
                "subject", subject,
                "htmlContent", html,
                "headers", Map.of("X-Order-Delivery-Id", deliveryId.toString())
        )).retrieve().toBodilessEntity();
    }
}
