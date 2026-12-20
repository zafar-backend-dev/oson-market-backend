package uz.osonmarket.contact.dto.request;

import jakarta.validation.constraints.NotNull;

public record ContactEnabledRequest(
        @NotNull Boolean enabled
) {
}