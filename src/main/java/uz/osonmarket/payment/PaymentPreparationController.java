package uz.osonmarket.payment;

import jakarta.validation.Valid;
import java.util.Locale;
import java.util.UUID;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders/{orderId}/payment")
public class PaymentPreparationController {
    private final PaymentPreparationService service;

    public PaymentPreparationController(PaymentPreparationService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<PaymentPreparationDto.Options> options(@PathVariable UUID orderId,
            @AuthenticationPrincipal Jwt jwt, Locale locale) {
        return privateResponse(service.options(UUID.fromString(jwt.getSubject()), orderId, locale));
    }

    @PostMapping("/instructions")
    public ResponseEntity<PaymentPreparationDto.Instructions> prepare(@PathVariable UUID orderId,
            @AuthenticationPrincipal Jwt jwt, @RequestHeader("Idempotency-Key") UUID key,
            @Valid @RequestBody PaymentPreparationDto.Prepare request, Locale locale) {
        return privateResponse(service.prepare(UUID.fromString(jwt.getSubject()), orderId, key, request, locale));
    }

    @PostMapping("/cash")
    public ResponseEntity<PaymentPreparationDto.Application> cash(@PathVariable UUID orderId,
            @AuthenticationPrincipal Jwt jwt, @RequestHeader("Idempotency-Key") UUID key,
            @Valid @RequestBody PaymentPreparationDto.Cash request) {
        return privateResponse(service.cash(UUID.fromString(jwt.getSubject()), orderId, key, request));
    }

    private static <T> ResponseEntity<T> privateResponse(T body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }
}
