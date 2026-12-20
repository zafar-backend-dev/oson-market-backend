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
    private boolean outboundEnabled = true;
    @Value("${app.auth-email-enabled:false}")
    private boolean authEmailEnabled;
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

    @Value("${app.outbound-enabled:true}")
    void configureOutbound(boolean enabled) {
        this.outboundEnabled = enabled;
    }

    public void sendCode(String email, String purpose, String code, long ttlSeconds, Locale locale) {
        try {
            if (!outboundEnabled && !authEmailEnabled) throw new RestClientException("Outbound email is disabled");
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
        String unopened = ru ? "Открытие ссылки не удаляет аккаунт. Вам нужно подтвердить решение на сайте."
                : "Havolani ochish hisobni o‘chirmaydi. Qaroringizni saytda tasdiqlaysiz.";
        String help = ru ? "Помощь" : "Yordam";
        String html = """
                <!doctype html><html lang="%s"><head><meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1"><title>%s</title></head>
                <body style="margin:0;background:#f3edf9;color:#16291f;font:16px Arial,sans-serif">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="background:#f3edf9">
                <tr><td align="center" style="padding:28px 12px">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0"
                  style="max-width:540px;background:#fff;border:1px solid #dce9df;border-radius:20px">
                <tr><td align="center" style="background:#eee5f8;padding:26px;border-radius:20px 20px 0 0">
                <img src="https://api.osonmarket24.uz/api/site/logo" alt="Oson Market" width="150"
                  style="display:block;max-width:100%%;height:auto;margin:auto">
                </td></tr><tr><td style="padding:28px 24px;line-height:1.55">
                <h1 style="margin:0 0 14px;color:#123b28;font-size:26px;line-height:1.2">%s</h1>
                <p style="margin:0 0 10px;font-weight:bold">%s</p><p style="margin:0 0 10px">%s</p>
                <p style="margin:0;color:#41584a">%s</p>
                <table role="presentation" cellpadding="0" cellspacing="0" style="margin:22px 0">
                <tr><td bgcolor="#5d228e" style="border-radius:10px">
                <a href="%s" style="display:inline-block;color:#fff;border-radius:10px;padding:13px 18px;
                  font-weight:bold;text-decoration:none">%s</a></td></tr></table>
                <p style="margin:0 0 12px;padding:11px 14px;background:#f0e7fa;border-radius:9px;color:#52237a">%s</p>
                <p style="margin:0;color:#475f50;font-size:14px">%s</p>
                </td></tr><tr><td align="center" style="padding:16px;border-top:1px solid #e3ece5;font-size:13px">
                <a href="%s" style="color:#5d228e">osonmarket24.uz</a>
                <span style="padding:0 9px;color:#52675b">·</span>
                <a href="mailto:ziyatovzafar98@gmail.com" style="color:#5d228e">%s</a>
                </td></tr></table></td></tr></table></body></html>
                """.formatted(ru ? "ru" : "uz", subject, subject, org.springframework.web.util.HtmlUtils.htmlEscape(greeting),
                intro, unopened, link, action, expiry, safety, website, help);
        if (!outboundEnabled) throw new RestClientException("Outbound email is disabled");
        client.post().uri("/smtp/email").body(Map.of(
                "sender", Map.of("email", sender, "name", "Oson Market"),
                "to", List.of(Map.of("email", email)),
                "subject", subject,
                "textContent", greeting + "\n\n" + intro + "\n" + link + "\n" + expiry + "\n" + safety + "\n" + website,
                "htmlContent", html
        )).retrieve().toBodilessEntity();
    }

    public void sendHtml(String email, String subject, String html, UUID deliveryId) {
        if (!outboundEnabled) throw new RestClientException("Outbound email is disabled");
        client.post().uri("/smtp/email").body(Map.of(
                "sender", Map.of("email", sender, "name", "Oson Market"),
                "to", List.of(Map.of("email", email)),
                "subject", subject,
                "htmlContent", html,
                "headers", Map.of("X-Order-Delivery-Id", deliveryId.toString())
        )).retrieve().toBodilessEntity();
    }
}
