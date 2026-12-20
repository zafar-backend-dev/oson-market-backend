package uz.osonmarket.contact.controller;

import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import uz.osonmarket.contact.service.ContactService;
import uz.osonmarket.contact.dto.response.ContactResponse;

@RestController
@RequestMapping("/api/public/contact-methods")
public class PublicContactController {

    private final ContactService service;

    public PublicContactController(ContactService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<ContactResponse>> getContacts() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(service.getPublicContacts());
    }
}