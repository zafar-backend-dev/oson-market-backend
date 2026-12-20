package uz.osonmarket.payment;

import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders/{orderId}/payment/hamyon/attempts/{attemptId}")
class HamyonCardCopyController {

    private final HamyonV2RestoreService restore;

    HamyonCardCopyController(HamyonV2RestoreService restore) {
        this.restore = restore;
    }

    @PostMapping("/copy-card")
    public ResponseEntity<CardResponse> copyCard(
            @PathVariable UUID orderId,
            @PathVariable UUID attemptId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID owner = UUID.fromString(jwt.getSubject());

        var result = restore.restore(
                owner, orderId, attemptId);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new CardResponse(result.cardNumber()));
    }

    record CardResponse(String cardNumber) {
        @Override
        public String toString() {
            return "CardResponse[REDACTED]";
        }
    }
}