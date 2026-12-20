package uz.osonmarket.contact.dto.request;

import jakarta.validation.constraints.*;
import uz.osonmarket.contact.enums.ContactType;

public record ContactRequest(

        @NotNull
        ContactType type,

        @NotNull
        Boolean enabled,

        @NotBlank
        @Size(max = 150)
        String titleUz,

        @NotBlank
        @Size(max = 150)
        String titleRu,

        @NotBlank
        @Size(max = 2048)
        String value,

        @NotNull
        @Min(0)
        Integer sortOrder
) {
}