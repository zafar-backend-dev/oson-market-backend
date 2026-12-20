package uz.osonmarket.contact.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import uz.osonmarket.contact.service.ContactService;
import uz.osonmarket.contact.dto.request.ContactRequest;
import uz.osonmarket.contact.dto.request.ContactEnabledRequest;
import uz.osonmarket.contact.dto.response.ContactResponse;

@RestController
@RequestMapping("/api/admin/contact-methods")
public class AdminContactController {

    private final ContactService service;

    public AdminContactController(ContactService service) {
        this.service = service;
    }

    @GetMapping
    public List<ContactResponse> getAll() {
        return service.getAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContactResponse create(
            @Valid @RequestBody ContactRequest request
    ) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public ContactResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody ContactRequest request
    ) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/enabled")
    public ContactResponse setEnabled(
            @PathVariable UUID id,
            @Valid @RequestBody ContactEnabledRequest request
    ) {
        return service.setEnabled(id, request.enabled());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}