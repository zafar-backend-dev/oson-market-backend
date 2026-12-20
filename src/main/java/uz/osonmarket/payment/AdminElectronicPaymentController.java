package uz.osonmarket.payment;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/electronic-payment-systems")
public class AdminElectronicPaymentController {
    private final ElectronicPaymentSettingsService service;

    public AdminElectronicPaymentController(ElectronicPaymentSettingsService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<AdminElectronicPaymentDto.Catalog> list() {
        return response(service.list());
    }

    @GetMapping("/active")
    public ResponseEntity<AdminElectronicPaymentDto.Active> active() {
        return response(service.active());
    }

    @PutMapping("/active")
    public ResponseEntity<AdminElectronicPaymentDto.Active> activate(
            @Valid @RequestBody AdminElectronicPaymentDto.Activation input) {
        return response(service.activate(input.system()));
    }

    @GetMapping("/hamyon-api/configuration")
    public ResponseEntity<AdminElectronicPaymentDto.HamyonConfiguration> configuration() {
        return response(service.configuration());
    }

    @PutMapping("/hamyon-api/configuration")
    public ResponseEntity<AdminElectronicPaymentDto.HamyonConfiguration> saveConfiguration(
            @Valid @RequestBody AdminElectronicPaymentDto.SaveHamyon input) {
        return response(service.saveHamyonConfiguration(input.shopId(), input.shopKey(), input.bankCardId()));
    }

    @GetMapping("/hamyon-api/readiness")
    public ResponseEntity<AdminElectronicPaymentDto.Readiness> readiness() {
        return response(service.readiness());
    }

    @GetMapping("/hamyon-api/bank-cards")
    public ResponseEntity<List<AdminElectronicPaymentDto.Card>> bankCards() {
        return response(service.hamyonCards());
    }

    private static <T> ResponseEntity<T> response(T body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }
}
