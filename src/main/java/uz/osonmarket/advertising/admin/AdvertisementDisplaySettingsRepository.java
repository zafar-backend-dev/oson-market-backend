package uz.osonmarket.advertising.admin;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface AdvertisementDisplaySettingsRepository
        extends JpaRepository<AdvertisementDisplaySettings, UUID> {
}