package uz.osonmarket.contact.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import uz.osonmarket.contact.entity.ContactMethod;

public interface ContactRepository
        extends JpaRepository<ContactMethod, UUID> {

    List<ContactMethod>
        findAllByOrderBySortOrderAscCreatedAtAscIdAsc();

    List<ContactMethod>
        findAllByEnabledTrueOrderBySortOrderAscCreatedAtAscIdAsc();
}