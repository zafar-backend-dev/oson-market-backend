package uz.osonmarket.payment;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders/{orderId}/payment-receipts")
class PaymentReceiptController {
    private final PaymentReceiptService receipts;

    PaymentReceiptController(PaymentReceiptService receipts) {
        this.receipts = receipts;
    }

    @GetMapping
    ResponseEntity<List<PaymentReceiptService.Summary>> list(@PathVariable UUID orderId, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(receipts.list(owner(jwt), orderId));
    }

    @GetMapping("/{id}")
    ResponseEntity<byte[]> file(@PathVariable UUID orderId, @PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        var receipt = receipts.file(owner(jwt), orderId, id);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(receipt.number() + ".pdf").build().toString())
                .header("X-Content-Type-Options", "nosniff").body(receipt.bytes());
    }

    @GetMapping("/{id}/preview")
    ResponseEntity<PaymentReceiptService.Preview> preview(@PathVariable UUID orderId, @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page, @AuthenticationPrincipal Jwt jwt) throws IOException {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(receipts.preview(receipts.file(owner(jwt), orderId, id), page));
    }

    private static UUID owner(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}

