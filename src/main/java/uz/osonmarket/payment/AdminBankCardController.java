package uz.osonmarket.payment;

import jakarta.validation.Valid;

import java.util.List;
import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/payment-bank-cards")
public class AdminBankCardController {
    private final AdminBankCardService service;

    public AdminBankCardController(AdminBankCardService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<AdminBankCardDto.Card>> list() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.list());
    }

    @PostMapping
    public ResponseEntity<AdminBankCardDto.Card> add(@Valid @RequestBody AdminBankCardDto.Create input) {
        return created(service.add(input));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<AdminBankCardDto.Card> edit(@PathVariable UUID id, @Valid @RequestBody AdminBankCardDto.Edit input) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.edit(id, input));
    }

    @PatchMapping("/{id}/activation")
    public ResponseEntity<AdminBankCardDto.Card> activate(
            @PathVariable UUID id, @Valid @RequestBody AdminBankCardDto.Activation input) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.activate(id, input.active()));
    }

    @PostMapping("/{id}/replacement")
    public ResponseEntity<AdminBankCardDto.Card> replace(
            @PathVariable UUID id, @Valid @RequestBody AdminBankCardDto.Replace input) {
        return created(service.replace(id, input));
    }

    private static ResponseEntity<AdminBankCardDto.Card> created(AdminBankCardDto.Card card) {
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore()).body(card);
    }
}
