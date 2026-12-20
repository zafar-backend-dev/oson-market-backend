package uz.osonmarket.advertising.admin;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Collections;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AdvertisementPackagePreparationService {

    private final AdvertisementPackageRepository packages;

    AdvertisementPackagePreparationService(
            AdvertisementPackageRepository packages) {
        this.packages = packages;
    }

    record Resource(
        String path,
        String contentType,
        long sizeBytes
    ) {}

    record PreparedPackage(
        UUID advertisementId,
        AdvertisementPackageId.LocaleSlot locale,
        String sha256,
        String indexHtml,
        List<Resource> resources,
        long expandedSizeBytes,
        boolean containsJavaScript
    ) {}

    record PreviewResource(
        String path,
        String contentType,
        byte[] content
    ) {
        PreviewResource {
            content = content.clone();
        }

        @Override
        public byte[] content() {
            return content.clone();
        }
    }

    record PreviewPackage(
        PreparedPackage metadata,
        Map<String, PreviewResource> resources
    ) {
        PreviewPackage {
            resources = Collections.unmodifiableMap(
                new LinkedHashMap<>(resources)
            );
        }
    }

    @Transactional(readOnly = true)
    public PreparedPackage prepare(
            UUID advertisementId,
            AdvertisementPackageId.LocaleSlot locale) {

        return prepareInternal(
            advertisementId, locale, false
        ).metadata();
    }

    @Transactional(readOnly = true)
    public PreviewPackage preparePreview(
            UUID advertisementId,
            AdvertisementPackageId.LocaleSlot locale) {

        return prepareInternal(
            advertisementId, locale, true
        );
    }

    private PreviewPackage prepareInternal(
            UUID advertisementId,
            AdvertisementPackageId.LocaleSlot locale,
            boolean includeResources) {

        Objects.requireNonNull(advertisementId);
        Objects.requireNonNull(locale);

        var id = new AdvertisementPackageId(
            advertisementId, locale
        );

        var item = packages.findById(id)
            .orElseThrow(
                AdvertisementPackagePreparationService::invalid
            );

        if (!id.equals(item.getId())) {
            throw invalid();
        }

        byte[] archive = item.getArchiveContent();

        if (archive.length != item.getArchiveSizeBytes()
                || !sha256(archive).equals(item.getSha256())) {
            throw invalid();
        }

        var files = AdvertisementPackageReader.read(archive);

        for (var entry : files.entrySet()) {
            AdvertisementPackageFilePolicy.validateFile(
                entry.getKey(),
                entry.getValue()
            );
        }

        AdvertisementPackageResourcePolicy
            .validateResources(files);

        long expandedSize = files.values()
            .stream()
            .mapToLong(bytes -> bytes.length)
            .sum();

        if (expandedSize != item.getExpandedSizeBytes()
                || files.size() != item.getFileCount()) {
            throw invalid();
        }

        var resources = files.entrySet()
            .stream()
            .filter(entry ->
                !"index.html".equals(entry.getKey()))
            .map(entry -> new Resource(
                entry.getKey(),
                contentType(entry.getKey()),
                entry.getValue().length
            ))
            .toList();

        boolean containsJavaScript = resources.stream()
            .anyMatch(resource ->
                "text/javascript".equals(
                    resource.contentType()
                ));

        var metadata = new PreparedPackage(
            advertisementId,
            locale,
            item.getSha256(),
            new String(
                files.get("index.html"),
                StandardCharsets.UTF_8
            ),
            resources,
            expandedSize,
            containsJavaScript
        );

        Map<String, PreviewResource> previewResources =
            new LinkedHashMap<>();

        if (includeResources) {
            for (var resource : resources) {

                if ("text/javascript".equals(resource.contentType())) {
                    continue;
                }

                byte[] content = files.get(resource.path());

                if (content == null
                        || content.length != resource.sizeBytes()) {
                    throw invalid();
                }

                previewResources.put(
                    resource.path(),
                    new PreviewResource(
                        resource.path(),
                        resource.contentType(),
                        content
                    )
                );
            }
        }

        return new PreviewPackage(
            metadata,
            previewResources
        );
    }

    private static String contentType(String path) {

        String extension = path.substring(
            path.lastIndexOf('.') + 1
        ).toLowerCase(Locale.ROOT);

        return switch (extension) {
            case "css" -> "text/css";
            case "js" -> "text/javascript";
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            case "mp4" -> "video/mp4";
            default -> throw invalid();
        };
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256")
                    .digest(bytes)
            );
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(
                "SHA-256 unavailable", ex
            );
        }
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException(
            "Invalid stored advertisement package"
        );
    }
}