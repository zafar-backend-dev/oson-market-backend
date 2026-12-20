package uz.osonmarket.catalog.admin.product;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record BulkProductStatusRequest(

        @NotEmpty
        @Size(max = 50)
        List<@NotNull UUID> productIds,

        @NotNull
        @Pattern(regexp = "ACTIVE|DRAFT|ARCHIVED")
        String status

) {}