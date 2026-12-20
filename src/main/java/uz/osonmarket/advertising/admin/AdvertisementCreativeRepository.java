package uz.osonmarket.advertising.admin;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface AdvertisementCreativeRepository
    extends JpaRepository<
        AdvertisementCreative,
        AdvertisementCreativeId
    > {

    List<AdvertisementCreative> findAllByAdvertisementId(
        UUID advertisementId
    );

    Optional<AdvertisementCreative>
        findByAdvertisementIdAndLocale(
            UUID advertisementId,
            AdvertisementCreative.LocaleSlot locale
        );
}