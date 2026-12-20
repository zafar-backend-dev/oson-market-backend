package uz.osonmarket.advertising.admin;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdvertisementPackagePreparationServiceTest {

    private AdvertisementPackageRepository repository;
    private AdvertisementPackagePreparationService service;
    private AdvertisementPackageId id;

    @BeforeEach
    void setup() {
        repository = mock(
            AdvertisementPackageRepository.class
        );

        service = new AdvertisementPackagePreparationService(
            repository
        );

        id = new AdvertisementPackageId(
            UUID.randomUUID(),
            AdvertisementPackageId.LocaleSlot.UNIVERSAL
        );
    }

    private Map<String, String> validFiles() {
        Map<String, String> files = new LinkedHashMap<>();

        files.put(
            "index.html",
            """
            <!doctype html>
            <html>
            <head>
              <link rel="stylesheet" href="style.css">
            </head>
            <body>
              <h1>Oson Market</h1>
            </body>
            </html>
            """
        );

        files.put(
            "style.css",
            "h1 { color: green; }"
        );

        return files;
    }

    private byte[] archive(Map<String, String> files)
            throws Exception {

        var output = new ByteArrayOutputStream();

        try (var zip = new ZipOutputStream(output)) {
            for (var entry : files.entrySet()) {

                zip.putNextEntry(
                    new ZipEntry(entry.getKey())
                );

                zip.write(
                    entry.getValue().getBytes(
                        StandardCharsets.UTF_8
                    )
                );

                zip.closeEntry();
            }
        }

        return output.toByteArray();
    }

    private long expanded(Map<String, String> files) {
        return files.values().stream()
            .mapToLong(value -> value.getBytes(
                StandardCharsets.UTF_8
            ).length)
            .sum();
    }

    private String hash(byte[] archive) throws Exception {
        return HexFormat.of().formatHex(
            MessageDigest.getInstance("SHA-256")
                .digest(archive)
        );
    }

    private AdvertisementPackage stored(
            Map<String, String> files) throws Exception {

        byte[] bytes = archive(files);

        return new AdvertisementPackage(
            id,
            "banner.zip",
            bytes,
            expanded(files),
            files.size(),
            hash(bytes),
            Instant.now()
        );
    }

    private void use(AdvertisementPackage item) {
        when(repository.findById(id))
            .thenReturn(Optional.of(item));
    }

    private AdvertisementPackagePreparationService.PreparedPackage
            prepare() {

        return service.prepare(
            id.getAdvertisementId(),
            id.getLocale()
        );
    }

    @Test
    void preparesValidPackage() throws Exception {

        var item = stored(validFiles());
        use(item);

        var result = prepare();

        assertEquals(
            id.getAdvertisementId(),
            result.advertisementId()
        );

        assertEquals(id.getLocale(), result.locale());
        assertEquals(item.getSha256(), result.sha256());

        assertTrue(
            result.indexHtml().contains("Oson Market")
        );

        assertEquals(1, result.resources().size());
        assertFalse(result.containsJavaScript());
    }

    @Test
    void identifiesCssResource() throws Exception {

        use(stored(validFiles()));

        var resource = prepare().resources().get(0);

        assertEquals("style.css", resource.path());
        assertEquals("text/css", resource.contentType());
        assertTrue(resource.sizeBytes() > 0);
    }

    @Test
    void identifiesJavaScriptWithoutExecution()
            throws Exception {

        var files = validFiles();

        files.put(
            "script.js",
            "document.title = 'Demo';"
        );

        use(stored(files));

        var result = prepare();

        assertTrue(result.containsJavaScript());

        assertTrue(result.resources().stream()
            .anyMatch(resource ->
                "text/javascript".equals(
                    resource.contentType()
                )));
    }

    @Test
    void rejectsMissingPackage() {

        when(repository.findById(id))
            .thenReturn(Optional.empty());

        assertThrows(
            IllegalArgumentException.class,
            this::prepare
        );
    }

    @Test
    void rejectsWrongIdentity() throws Exception {

        var files = validFiles();
        var bytes = archive(files);

        var otherId = new AdvertisementPackageId(
            UUID.randomUUID(),
            id.getLocale()
        );

        use(new AdvertisementPackage(
            otherId,
            "banner.zip",
            bytes,
            expanded(files),
            files.size(),
            hash(bytes),
            Instant.now()
        ));

        assertThrows(
            IllegalArgumentException.class,
            this::prepare
        );
    }

    @Test
    void rejectsIncorrectHash() throws Exception {

        var files = validFiles();
        var bytes = archive(files);

        use(new AdvertisementPackage(
            id,
            "banner.zip",
            bytes,
            expanded(files),
            files.size(),
            "0".repeat(64),
            Instant.now()
        ));

        assertThrows(
            IllegalArgumentException.class,
            this::prepare
        );
    }

    @Test
    void rejectsIncorrectExpandedSize()
            throws Exception {

        var files = validFiles();
        var bytes = archive(files);

        use(new AdvertisementPackage(
            id,
            "banner.zip",
            bytes,
            expanded(files) + 1,
            files.size(),
            hash(bytes),
            Instant.now()
        ));

        assertThrows(
            IllegalArgumentException.class,
            this::prepare
        );
    }

    @Test
    void rejectsIncorrectFileCount()
            throws Exception {

        var files = validFiles();
        var bytes = archive(files);

        use(new AdvertisementPackage(
            id,
            "banner.zip",
            bytes,
            expanded(files),
            files.size() + 1,
            hash(bytes),
            Instant.now()
        ));

        assertThrows(
            IllegalArgumentException.class,
            this::prepare
        );
    }

    @Test
    void rejectsMissingIndex() throws Exception {

        var files = validFiles();
        files.remove("index.html");

        use(stored(files));

        assertThrows(
            IllegalArgumentException.class,
            this::prepare
        );
    }

    @Test
    void rejectsForbiddenHtml() throws Exception {

        var files = validFiles();

        files.put(
            "index.html",
            "<html><body><form></form></body></html>"
        );

        use(stored(files));

        assertThrows(
            IllegalArgumentException.class,
            this::prepare
        );
    }

    @Test
    void rejectsExternalResource() throws Exception {

        var files = validFiles();

        files.put(
            "index.html",
            """
            <html><body>
            <img src="https://example.com/banner.png">
            </body></html>
            """
        );

        use(stored(files));

        assertThrows(
            IllegalArgumentException.class,
            this::prepare
        );
    }

    @Test
    void rejectsMissingLocalResource() throws Exception {

        var files = validFiles();

        files.put(
            "index.html",
            "<html><body><img src='missing.png'></body></html>"
        );

        use(stored(files));

        assertThrows(
            IllegalArgumentException.class,
            this::prepare
        );
    }

    @Test
    void preparationDoesNotWriteDatabase()
            throws Exception {

        use(stored(validFiles()));

        prepare();

        verify(repository).findById(id);
        verifyNoMoreInteractions(repository);
    }


    private byte[] previewText(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private byte[] previewImage(String format)
            throws Exception {

        var output = new ByteArrayOutputStream();

        var image = new java.awt.image.BufferedImage(
            32, 32,
            java.awt.image.BufferedImage.TYPE_INT_RGB
        );

        assertTrue(javax.imageio.ImageIO.write(
            image, format, output
        ));

        return output.toByteArray();
    }

    private byte[] previewVideo() {

        return java.nio.ByteBuffer.allocate(34)
            .putInt(16)
            .putInt(0x66747970)
            .putInt(0x69736f6d)
            .putInt(0)
            .putInt(9)
            .putInt(0x6d6f6f76)
            .put((byte) 1)
            .putInt(9)
            .putInt(0x6d646174)
            .put((byte) 1)
            .array();
    }

    private void useBinaryResource(
            String name,
            byte[] content) throws Exception {

        Map<String, byte[]> files =
            new LinkedHashMap<>();

        validFiles().forEach((key, value) ->
            files.put(key, previewText(value))
        );

        files.put(name, content);

        var output = new ByteArrayOutputStream();

        try (var zip = new ZipOutputStream(output)) {
            for (var entry : files.entrySet()) {
                zip.putNextEntry(
                    new ZipEntry(entry.getKey())
                );
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }

        byte[] bytes = output.toByteArray();

        long size = files.values().stream()
            .mapToLong(value -> value.length)
            .sum();

        use(new AdvertisementPackage(
            id,
            "preview.zip",
            bytes,
            size,
            files.size(),
            hash(bytes),
            Instant.now()
        ));
    }

    private AdvertisementPackagePreparationService.PreviewPackage
            preview() {

        return service.preparePreview(
            id.getAdvertisementId(),
            id.getLocale()
        );
    }

    @Test
    void previewPreservesCssBytes() throws Exception {

        var files = validFiles();
        use(stored(files));

        var resource = preview().resources()
            .get("style.css");

        assertEquals("text/css", resource.contentType());

        assertArrayEquals(
            previewText(files.get("style.css")),
            resource.content()
        );
    }

    @Test
    void previewPreservesPngBytes() throws Exception {

        byte[] bytes = previewImage("PNG");

        useBinaryResource("banner.png", bytes);

        var resource = preview().resources()
            .get("banner.png");

        assertEquals("image/png", resource.contentType());
        assertArrayEquals(bytes, resource.content());
    }

    @Test
    void previewPreservesJpegBytes() throws Exception {

        byte[] bytes = previewImage("JPEG");

        useBinaryResource("banner.jpg", bytes);

        var resource = preview().resources()
            .get("banner.jpg");

        assertEquals("image/jpeg", resource.contentType());
        assertArrayEquals(bytes, resource.content());
    }

    @Test
    void previewPreservesMp4Structure() throws Exception {

        byte[] bytes = previewVideo();

        AdvertisementPackageFilePolicy.validateFile(
            "banner.mp4", bytes
        );

        useBinaryResource("banner.mp4", bytes);

        var resource = preview().resources()
            .get("banner.mp4");

        assertEquals("video/mp4", resource.contentType());
        assertArrayEquals(bytes, resource.content());
    }

    @Test
    void previewExcludesJavaScript() throws Exception {

        var files = validFiles();

        files.put(
            "script.js",
            "document.title = 'Demo';"
        );

        use(stored(files));

        var result = preview();

        assertTrue(
            result.metadata().containsJavaScript()
        );

        assertFalse(
            result.resources().containsKey("script.js")
        );

        assertTrue(
            result.resources().containsKey("style.css")
        );
    }

    @Test
    void previewResourceMapIsImmutable()
            throws Exception {

        use(stored(validFiles()));

        var resources = preview().resources();

        assertThrows(
            UnsupportedOperationException.class,
            resources::clear
        );
    }

    @Test
    void previewResourceBytesAreImmutable()
            throws Exception {

        var files = validFiles();

        use(stored(files));

        var resource = preview().resources()
            .get("style.css");

        byte[] copy = resource.content();

        copy[0] = 0;

        assertArrayEquals(
            previewText(files.get("style.css")),
            resource.content()
        );
    }

    @Test
    void previewSeparatesUzAndRu()
            throws Exception {

        UUID advertisementId = UUID.randomUUID();

        id = new AdvertisementPackageId(
            advertisementId,
            AdvertisementPackageId.LocaleSlot.UZ
        );

        var uzFiles = validFiles();

        uzFiles.put(
            "style.css",
            "h1 { color: green; }"
        );

        use(stored(uzFiles));

        var uz = preview();

        id = new AdvertisementPackageId(
            advertisementId,
            AdvertisementPackageId.LocaleSlot.RU
        );

        var ruFiles = validFiles();

        ruFiles.put(
            "style.css",
            "h1 { color: blue; }"
        );

        use(stored(ruFiles));

        var ru = preview();

        assertEquals(
            AdvertisementPackageId.LocaleSlot.UZ,
            uz.metadata().locale()
        );

        assertEquals(
            AdvertisementPackageId.LocaleSlot.RU,
            ru.metadata().locale()
        );

        assertArrayEquals(
            previewText(uzFiles.get("style.css")),
            uz.resources().get("style.css").content()
        );

        assertArrayEquals(
            previewText(ruFiles.get("style.css")),
            ru.resources().get("style.css").content()
        );
    }

    @Test
    void previewRejectsIncorrectHash()
            throws Exception {

        var files = validFiles();
        byte[] bytes = archive(files);

        use(new AdvertisementPackage(
            id,
            "preview.zip",
            bytes,
            expanded(files),
            files.size(),
            "0".repeat(64),
            Instant.now()
        ));

        assertThrows(
            IllegalArgumentException.class,
            this::preview
        );
    }

    @Test
    void previewDoesNotWriteDatabase()
            throws Exception {

        use(stored(validFiles()));

        preview();

        verify(repository).findById(id);
        verifyNoMoreInteractions(repository);
    }

}
