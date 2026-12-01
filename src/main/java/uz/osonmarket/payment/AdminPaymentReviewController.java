package uz.osonmarket.payment;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/payments")
public class AdminPaymentReviewController {
    private final AdminPaymentReviewService service;

    public AdminPaymentReviewController(AdminPaymentReviewService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<PagedModel<AdminPaymentReviewDto.Summary>> list(
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) UUID orderId, Pageable page) {
        return response(service.list(status, orderId, page));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AdminPaymentReviewDto.Detail> detail(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return response(service.detail(id, subject(jwt)));
    }

    @PostMapping("/{id}/review")
    public ResponseEntity<AdminPaymentReviewDto.Detail> review(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return response(service.review(id, subject(jwt)));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<AdminPaymentReviewDto.Detail> approve(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Idempotency-Key") UUID key, @Valid @RequestBody AdminPaymentReviewDto.Approve request) {
        return response(service.approve(id, subject(jwt), key, request));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<AdminPaymentReviewDto.Detail> reject(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AdminPaymentReviewDto.Reject request) {
        return response(service.reject(id, subject(jwt), request.reason().strip()));
    }

    private static UUID subject(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    private static <T> ResponseEntity<T> response(T value) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(value);
    }
}
