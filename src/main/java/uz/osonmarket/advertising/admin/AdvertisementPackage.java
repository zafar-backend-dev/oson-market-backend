package uz.osonmarket.advertising.admin;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "advertisement_packages")
public class AdvertisementPackage {

    @EmbeddedId
    private AdvertisementPackageId id;

    @Column(
        name = "original_filename",
        nullable = false,
        length = 255
    )
    private String originalFilename;

    @Column(
        name = "archive_content",
        nullable = false,
        columnDefinition = "bytea"
    )
    private byte[] archiveContent;

    @Column(name = "archive_size_bytes", nullable = false)
    private long archiveSizeBytes;

    @Column(name = "expanded_size_bytes", nullable = false)
    private long expandedSizeBytes;

    @Column(name = "file_count", nullable = false)
    private int fileCount;

    @Column(name = "sha256", nullable = false, length = 64)
    private String sha256;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected AdvertisementPackage() {}

    AdvertisementPackage(
            AdvertisementPackageId id,
            String originalFilename,
            byte[] archiveContent,
            long expandedSizeBytes,
            int fileCount,
            String sha256,
            Instant now) {

        this.id = Objects.requireNonNull(id);
        this.createdAt = Objects.requireNonNull(now);

        replaceContent(
            originalFilename,
            archiveContent,
            expandedSizeBytes,
            fileCount,
            sha256,
            now
        );
    }

    void replaceContent(
            String filename,
            byte[] content,
            long expandedSize,
            int count,
            String hash,
            Instant now) {

        if (filename == null
                || filename.isBlank()
                || filename.length() > 255
                || content == null
                || content.length == 0
                || content.length > 31457280
                || expandedSize < 1
                || expandedSize > 52428800
                || count < 1
                || count > 100
                || hash == null
                || !hash.matches("[0-9a-f]{64}")
                || now == null
                || now.isBefore(createdAt)
                || (updatedAt != null && now.isBefore(updatedAt))) {

            throw new IllegalArgumentException(
                "Invalid advertisement package metadata"
            );
        }

        this.originalFilename = filename;
        this.archiveContent = content.clone();
        this.archiveSizeBytes = content.length;
        this.expandedSizeBytes = expandedSize;
        this.fileCount = count;
        this.sha256 = hash;
        this.updatedAt = now;
    }

    public AdvertisementPackageId getId() {
        return id;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    byte[] getArchiveContent() {
        return archiveContent.clone();
    }

    public long getArchiveSizeBytes() {
        return archiveSizeBytes;
    }

    public long getExpandedSizeBytes() {
        return expandedSizeBytes;
    }

    public int getFileCount() {
        return fileCount;
    }

    public String getSha256() {
        return sha256;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}