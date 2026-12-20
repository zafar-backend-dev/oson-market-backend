package uz.osonmarket.advertising.admin;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

interface AdvertisementPackageRepository
        extends JpaRepository<
            AdvertisementPackage,
            AdvertisementPackageId> {

    boolean existsById_AdvertisementId(UUID advertisementId);

    interface Metadata {

        AdvertisementPackageId getId();

        String getOriginalFilename();

        long getArchiveSizeBytes();

        long getExpandedSizeBytes();

        int getFileCount();

        String getSha256();

        Instant getCreatedAt();

        Instant getUpdatedAt();
    }

    @org.springframework.data.jpa.repository.Query("""
        select
            p.id as id,
            p.originalFilename as originalFilename,
            p.archiveSizeBytes as archiveSizeBytes,
            p.expandedSizeBytes as expandedSizeBytes,
            p.fileCount as fileCount,
            p.sha256 as sha256,
            p.createdAt as createdAt,
            p.updatedAt as updatedAt
        from AdvertisementPackage p
        where p.id.advertisementId = :advertisementId
        order by p.id.locale
        """)
    List<Metadata> findMetadataByAdvertisementId(
        @org.springframework.data.repository.query.Param(
            "advertisementId"
        ) UUID advertisementId
    );
}