package uz.osonmarket.contact.dto.response;

import java.time.Instant;
import java.util.UUID;
import uz.osonmarket.contact.enums.ContactType;

public record ContactResponse(
        UUID id,
        ContactType type,
        boolean enabled,
        String titleUz,
        String titleRu,
        String value,
        int sortOrder,
        Instant createdAt,
        Instant updatedAt
) {
}