package uz.osonmarket.advertising.admin;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.auth.persistence.AuthLocks;

@Service
class AdvertisementPackageService {

    private static final int MAX_ARCHIVE_BYTES = 31457280;

    private final AdvertisementRepository advertisements;
    private final AdvertisementDisplaySettingsRepository settings;
    private final AdvertisementPackageRepository packages;
    private final AdvertisementDispatchRepository dispatches;
    private final AuthLocks locks;

    AdvertisementPackageService(
            AdvertisementRepository advertisements,
            AdvertisementDisplaySettingsRepository settings,
            AdvertisementPackageRepository packages,
            AdvertisementDispatchRepository dispatches,
            AuthLocks locks) {

        this.advertisements = advertisements;
        this.settings = settings;
        this.packages = packages;
        this.dispatches = dispatches;
        this.locks = locks;
    }

    record View(
        UUID advertisementId,
        AdvertisementPackageId.LocaleSlot locale,
        String originalFilename,
        long archiveSizeBytes,
        long expandedSizeBytes,
        int fileCount,
        String sha256,
        Instant createdAt,
        Instant updatedAt
    ) {}

    @Transactional(readOnly = true)
    public List<View> list(UUID advertisementId) {

        requireAdvertisement(advertisementId);

        return packages
            .findMetadataByAdvertisementId(advertisementId)
            .stream()
            .map(item -> new View(
                item.getId().getAdvertisementId(),
                item.getId().getLocale(),
                item.getOriginalFilename(),
                item.getArchiveSizeBytes(),
                item.getExpandedSizeBytes(),
                item.getFileCount(),
                item.getSha256(),
                item.getCreatedAt(),
                item.getUpdatedAt()
            ))
            .toList();
    }

    @Transactional
    public View save(
            UUID advertisementId,
            AdvertisementPackageId.LocaleSlot locale,
            MultipartFile file) {

        if (advertisementId == null
                || locale == null
                || file == null
                || file.isEmpty()
                || file.getSize() < 1) {
            throw invalid();
        }

        if (file.getSize() > MAX_ARCHIVE_BYTES) {
            throw new AuthException(
                HttpStatus.PAYLOAD_TOO_LARGE,
                "advertisement.packageSize"
            );
        }

        locks.lock("advertisement:" + advertisementId);

        var ad = requireAdvertisement(advertisementId);

        if (ad.status != AdvertisementModel.Status.DRAFT
                && ad.status != AdvertisementModel.Status.PAUSED) {
            throw conflict();
        }

        if (dispatches.existsByAdvertisementId(advertisementId)) {
            throw conflict();
        }

        var display = settings.findById(advertisementId)
            .orElseThrow(() -> new AuthException(
                HttpStatus.CONFLICT,
                "advertisement.displaySettingsRequired"
            ));

        if (display.contentMode == null) {
            throw invalid();
        }

        boolean universal = display.contentMode ==
            AdvertisementDisplaySettings.ContentMode.UNIVERSAL;

        if (universal !=
                (locale == AdvertisementPackageId.LocaleSlot.UNIVERSAL)) {
            throw invalid();
        }

        String filename = validateFilename(
            file.getOriginalFilename()
        );

        byte[] archive;

        try (var stream = file.getInputStream()) {
            archive = stream.readNBytes(MAX_ARCHIVE_BYTES + 1);
        } catch (IOException ex) {
            throw invalid();
        }

        if (archive.length > MAX_ARCHIVE_BYTES) {
            throw new AuthException(
                HttpStatus.PAYLOAD_TOO_LARGE,
                "advertisement.packageSize"
            );
        }

        if (archive.length == 0
                || archive.length != file.getSize()) {
            throw invalid();
        }

        long expandedSize;
        int fileCount;

        try {
            java.util.Map<String, byte[]> files;

            try {
                files = AdvertisementPackageReader.read(archive);
            } catch (IllegalArgumentException ex) {
                throw new AuthException(
                    HttpStatus.BAD_REQUEST,
                    "advertisement.packageInvalidArchive"
                );
            }

            for (var entry : files.entrySet()) {
                try {
                    AdvertisementPackageFilePolicy.validateFile(
                        entry.getKey(),
                        entry.getValue()
                    );
                } catch (IllegalArgumentException ex) {
                    throw AuthException.withFields(
                        HttpStatus.BAD_REQUEST,
                        "advertisement.packageInvalidFile",
                        java.util.List.of(
                            "file=" + entry.getKey(),
                            "reason=INVALID_FILE"
                        )
                    );
                }
            }

            try {
                AdvertisementPackageResourcePolicy
                    .validateResources(files);
            } catch (AdvertisementPackageResourcePolicy.Diagnostic ex) {
                throw AuthException.withFields(
                    HttpStatus.BAD_REQUEST,
                    "advertisement.packageInvalidResource",
                    ex.fields()
                );
            } catch (IllegalArgumentException ex) {
                throw new AuthException(
                    HttpStatus.BAD_REQUEST,
                    "advertisement.packageInvalidResource"
                );
            }

            expandedSize = files.values()
                .stream()
                .mapToLong(bytes -> bytes.length)
                .sum();

            fileCount = files.size();

        } catch (IllegalArgumentException ex) {
            throw invalid();
        }

        String hash = sha256(archive);

        var id = new AdvertisementPackageId(
            advertisementId, locale
        );

        var existing = packages.findById(id);

        Instant now = Instant.now();

        AdvertisementPackage item;

        if (existing.isPresent()) {

            item = existing.get();

            if (now.isBefore(item.getUpdatedAt())) {
                now = item.getUpdatedAt();
            }

            item.replaceContent(
                filename,
                archive,
                expandedSize,
                fileCount,
                hash,
                now
            );

        } else {

            item = new AdvertisementPackage(
                id,
                filename,
                archive,
                expandedSize,
                fileCount,
                hash,
                now
            );
        }

        return view(packages.saveAndFlush(item));
    }

    private Advertisement requireAdvertisement(UUID id) {

        if (id == null) {
            throw invalid();
        }

        return advertisements.findById(id)
            .orElseThrow(() -> new AuthException(
                HttpStatus.NOT_FOUND,
                "advertisement.notFound"
            ));
    }

    private static String validateFilename(String filename) {

        if (filename == null
                || filename.isBlank()
                || filename.length() > 255
                || !filename.matches(
                    "[A-Za-z0-9_-][A-Za-z0-9._ -]*")
                || !filename.toLowerCase(Locale.ROOT)
                    .endsWith(".zip")) {
            throw invalid();
        }

        return filename;
    }

    private static String sha256(byte[] content) {

        try {
            return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256")
                    .digest(content)
            );
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(
                "SHA-256 unavailable", ex
            );
        }
    }

    private static View view(AdvertisementPackage item) {

        return new View(
            item.getId().getAdvertisementId(),
            item.getId().getLocale(),
            item.getOriginalFilename(),
            item.getArchiveSizeBytes(),
            item.getExpandedSizeBytes(),
            item.getFileCount(),
            item.getSha256(),
            item.getCreatedAt(),
            item.getUpdatedAt()
        );
    }

    private static AuthException invalid() {
        return new AuthException(
            HttpStatus.BAD_REQUEST,
            "advertisement.invalidCreative"
        );
    }

    private static AuthException conflict() {
        return new AuthException(
            HttpStatus.CONFLICT,
            "advertisement.invalidStatus"
        );
    }
}