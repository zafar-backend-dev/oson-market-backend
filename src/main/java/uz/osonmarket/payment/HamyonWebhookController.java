package uz.osonmarket.payment;

import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments/hamyon")
class HamyonWebhookController {

    private final HamyonWebhookService webhooks;
    private final HamyonPaymentStatusService status;
    private final HamyonV2WebhookService v2Webhooks;
    private final JdbcTemplate jdbc;
    private final HamyonV2ConfigurationService configuration;

    HamyonWebhookController(
            HamyonWebhookService webhooks,
            HamyonPaymentStatusService status,
            HamyonV2WebhookService v2Webhooks,
            JdbcTemplate jdbc,
            HamyonV2ConfigurationService configuration) {

        this.webhooks = webhooks;
        this.status = status;
        this.v2Webhooks = v2Webhooks;
        this.jdbc = jdbc;
        this.configuration = configuration;
    }

    @PostMapping(
            path = "/prepare",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<Void> prepare(
            @RequestBody MultiValueMap<String, String> form) {

        if (isV2(form)) {
            v2Webhooks.accept(form, false);
        } else {
            webhooks.accept(form, false);
        }

        return ResponseEntity.ok().build();
    }

    @PostMapping(
            path = "/complete",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<Void> complete(
            @RequestBody MultiValueMap<String, String> form) {

        if (isV2(form)) {
            v2Webhooks.accept(form, true);
        } else {
            UUID attempt = webhooks.accept(form, true);

            if (attempt != null) {
                status.verifyDue(attempt);
            }
        }

        return ResponseEntity.ok().build();
    }

    private boolean isV2(
            MultiValueMap<String, String> form) {

        if (!configuration.enabled()) {
            return false;
        }

        String raw = form.getFirst("order_id");

        if (raw == null) {
            return false;
        }

        UUID id;

        try {
            id = UUID.fromString(raw);
        } catch (IllegalArgumentException invalid) {
            return false;
        }

        return Boolean.TRUE.equals(
                jdbc.queryForObject("""
                        SELECT EXISTS (
                            SELECT 1
                            FROM hamyon_v2_payments
                            WHERE id = ?
                        )
                        """, Boolean.class, id));
    }
}