package uz.osonmarket.payment;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/payment-methods")
public class AdminPaymentMethodController {
    private final AdminPaymentMethodService service;

    public AdminPaymentMethodController(AdminPaymentMethodService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<AdminPaymentMethodService.MethodView>> list() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.list());
    }

    @PatchMapping("/{code}/activation")
    public ResponseEntity<Void> setEnabled(@PathVariable PaymentMethodCode code, @Valid @RequestBody Activation request) {
        service.setEnabled(code, request.enabled());
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    public record Activation(@NotNull Boolean enabled) {}
}
