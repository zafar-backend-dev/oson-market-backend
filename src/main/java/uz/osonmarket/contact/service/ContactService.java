package uz.osonmarket.contact.service;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import uz.osonmarket.contact.entity.ContactMethod;
import uz.osonmarket.contact.enums.ContactType;
import uz.osonmarket.contact.repository.ContactRepository;
import uz.osonmarket.contact.mapper.ContactMapper;
import uz.osonmarket.contact.dto.request.ContactRequest;
import uz.osonmarket.contact.dto.response.ContactResponse;

@Service
public class ContactService {

    private final ContactRepository repository;
    private final ContactMapper mapper;

    public ContactService(
            ContactRepository repository,
            ContactMapper mapper
    ) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<ContactResponse> getPublicContacts() {
        return repository
                .findAllByEnabledTrueOrderBySortOrderAscCreatedAtAscIdAsc()
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ContactResponse> getAll() {
        return repository
                .findAllByOrderBySortOrderAscCreatedAtAscIdAsc()
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public ContactResponse create(ContactRequest request) {
        validateValue(request.type(), request.value());

        ContactMethod entity = new ContactMethod();
        mapper.update(entity, request);

        return mapper.toResponse(
                repository.saveAndFlush(entity)
        );
    }

    @Transactional
    public ContactResponse update(
            UUID id,
            ContactRequest request
    ) {
        validateValue(request.type(), request.value());

        ContactMethod entity = find(id);
        mapper.update(entity, request);

        return mapper.toResponse(
                repository.saveAndFlush(entity)
        );
    }

    @Transactional
    public ContactResponse setEnabled(
            UUID id,
            boolean enabled
    ) {
        ContactMethod entity = find(id);

        if (enabled) {
            validateValue(
                    entity.getType(),
                    entity.getValue()
            );
        }

        entity.setEnabled(enabled);

        return mapper.toResponse(
                repository.saveAndFlush(entity)
        );
    }

    @Transactional
    public void delete(UUID id) {
        repository.delete(find(id));
    }

    private ContactMethod find(UUID id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "contact.notFound"
                        )
                );
    }

    private void validateValue(
            ContactType type,
            String rawValue
    ) {
        String value = rawValue.strip();

        boolean valid = switch (type) {
            case EMAIL ->
                    value.matches(
                        "^[^\\s@<>]+@[^\\s@<>]+\\.[^\\s@<>]+$"
                    );

            case PHONE ->
                    value.matches(
                        "^\\+?[0-9][0-9 ()-]{5,24}$"
                    );

            case WHATSAPP ->
                    value.matches("^\\+?[0-9]{7,15}$")
                    || isWebUrl(value);

            case SUPPORT ->
                    value.equals("/chat?thread=admin");

            default -> isWebUrl(value);
        };

        if (!valid) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "contact.invalidValue"
            );
        }
    }

    private boolean isWebUrl(String value) {
        try {
            URI uri = URI.create(value);

            return "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null
                    && uri.getUserInfo() == null;

        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}