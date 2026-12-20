package uz.osonmarket.contact.mapper;

import org.springframework.stereotype.Component;
import uz.osonmarket.contact.entity.ContactMethod;
import uz.osonmarket.contact.dto.request.ContactRequest;
import uz.osonmarket.contact.dto.response.ContactResponse;

@Component
public class ContactMapper {

    public ContactResponse toResponse(ContactMethod entity) {
        return new ContactResponse(
                entity.getId(),
                entity.getType(),
                entity.isEnabled(),
                entity.getTitleUz(),
                entity.getTitleRu(),
                entity.getValue(),
                entity.getSortOrder(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public void update(
            ContactMethod entity,
            ContactRequest request
    ) {
        entity.setType(request.type());
        entity.setEnabled(request.enabled());
        entity.setTitleUz(request.titleUz().strip());
        entity.setTitleRu(request.titleRu().strip());
        entity.setValue(request.value().strip());
        entity.setSortOrder(request.sortOrder());
    }
}