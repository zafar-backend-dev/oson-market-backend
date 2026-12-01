package uz.osonmarket.payment;

import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
class PaymentRefundController {
    private final PaymentRefundService refunds;

    PaymentRefundController(PaymentRefundService refunds) { this.refunds = refunds; }

    @GetMapping("/api/orders/{orderId}/refunds")
    ResponseEntity<List<PaymentRefundService.View>> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(refunds.list(UUID.fromString(jwt.getSubject()), orderId));
    }

    @GetMapping("/api/admin/payment-captures/{captureId}/refunds")
    ResponseEntity<PaymentRefundService.Summary> summary(@PathVariable UUID captureId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(refunds.summary(captureId));
    }

    @PostMapping("/api/admin/payment-captures/{captureId}/refunds")
    ResponseEntity<PaymentRefundService.View> confirm(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID captureId,
            @RequestHeader("Idempotency-Key") UUID key, @RequestBody PaymentRefundService.Request request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(refunds.confirm(UUID.fromString(jwt.getSubject()), captureId, key, request));
    }
}

