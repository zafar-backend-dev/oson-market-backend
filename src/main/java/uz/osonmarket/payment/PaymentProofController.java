package uz.osonmarket.payment;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/orders/{orderId}/payment/{paymentId}")
public class PaymentProofController {
    private final PaymentProofService service;

    public PaymentProofController(PaymentProofService service) {
        this.service = service;
    }

    @PutMapping(value = "/proof", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PaymentProofDto.Upload> upload(@PathVariable UUID orderId, @PathVariable UUID paymentId,
            @RequestPart("file") MultipartFile file, @AuthenticationPrincipal Jwt jwt) {
        return privateOk(service.upload(subject(jwt), orderId, paymentId, file));
    }

    @PostMapping("/submit")
    public ResponseEntity<PaymentProofDto.Submission> submit(@PathVariable UUID orderId, @PathVariable UUID paymentId,
            @Valid @RequestBody PaymentProofDto.Submit request, @AuthenticationPrincipal Jwt jwt) {
        return privateOk(service.submit(subject(jwt), orderId, paymentId, request.proofId()));
    }

    @GetMapping("/proof/metadata")
    public ResponseEntity<PaymentProofDto.Metadata> metadata(@PathVariable UUID orderId, @PathVariable UUID paymentId,
            @AuthenticationPrincipal Jwt jwt) {
        return privateOk(service.metadata(subject(jwt), orderId, paymentId));
    }

    @GetMapping("/proof")
    public ResponseEntity<byte[]> content(@PathVariable UUID orderId, @PathVariable UUID paymentId,
            @AuthenticationPrincipal Jwt jwt) {
        var image = service.content(subject(jwt), orderId, paymentId);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(image.mimeType()))
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "sandbox; default-src 'none'")
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .body(image.bytes());
    }

    private static UUID subject(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    private static <T> ResponseEntity<T> privateOk(T body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }
}
