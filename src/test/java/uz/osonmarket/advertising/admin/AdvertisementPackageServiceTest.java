package uz.osonmarket.advertising.admin;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.auth.persistence.AuthLocks;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AdvertisementPackageServiceTest {

    private AdvertisementRepository advertisements;
    private AdvertisementDisplaySettingsRepository settings;
    private AdvertisementPackageRepository packages;
    private AdvertisementDispatchRepository dispatches;
    private AuthLocks locks;

    private AdvertisementPackageService service;
    private Advertisement ad;
    private AdvertisementDisplaySettings display;

    private UUID id;

    private final AdvertisementPackageId.LocaleSlot universal =
        AdvertisementPackageId.LocaleSlot.UNIVERSAL;

    @BeforeEach
    void setup() {

        advertisements = mock(AdvertisementRepository.class);
        settings = mock(
            AdvertisementDisplaySettingsRepository.class
        );
        packages = mock(AdvertisementPackageRepository.class);
        dispatches = mock(
            AdvertisementDispatchRepository.class
        );
        locks = mock(AuthLocks.class);

        service = new AdvertisementPackageService(
            advertisements,
            settings,
            packages,
            dispatches,
            locks
        );

        id = UUID.randomUUID();

        ad = new Advertisement();
        ad.id = id;
        ad.status = AdvertisementModel.Status.DRAFT;

        display = new AdvertisementDisplaySettings();
        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.UNIVERSAL;

        when(advertisements.findById(id))
            .thenReturn(Optional.of(ad));

        when(settings.findById(id))
            .thenReturn(Optional.of(display));

        when(packages.saveAndFlush(any(AdvertisementPackage.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private byte[] zip(String name, String content)
            throws Exception {

        var output = new ByteArrayOutputStream();

        try (var zip = new ZipOutputStream(output)) {

            zip.putNextEntry(new ZipEntry(name));

            zip.write(
                content.getBytes(StandardCharsets.UTF_8)
            );

            zip.closeEntry();
        }

        return output.toByteArray();
    }

    private byte[] validZip() throws Exception {

        return zip(
            "index.html",
            "<!DOCTYPE html><html><head><title>Ad</title>"
            + "</head><body><div>Oson Market</div>"
            + "</body></html>"
        );
    }

    private MockMultipartFile upload(
            String filename,
            byte[] content) {

        return new MockMultipartFile(
            "file",
            filename,
            "application/zip",
            content
        );
    }

    private MockMultipartFile validUpload()
            throws Exception {

        return upload("advertisement.zip", validZip());
    }

    private void noWrite() {

        verify(packages, never())
            .saveAndFlush(any(AdvertisementPackage.class));
    }

    private AuthException diagnosticError(
            String html) throws Exception {

        var file = upload(
            "ad.zip", zip("index.html", html)
        );

        var error = assertThrows(
            AuthException.class,
            () -> service.save(id, universal, file)
        );

        noWrite();
        return error;
    }

    @Test
    void reportsForbiddenForm() throws Exception {
        var error = diagnosticError(
            "<form><input type='email'></form>"
        );

        assertEquals(
            "advertisement.packageInvalidResource",
            error.code()
        );

        assertTrue(error.fields().contains("file=index.html"));
        assertTrue(error.fields().contains("reason=FORBIDDEN_TAG"));
        assertTrue(error.fields().contains("detail=form"));
    }

    @Test
    void reportsForbiddenAttribute() throws Exception {
        var error = diagnosticError(
            "<div onclick='alert(1)'>Banner</div>"
        );

        assertTrue(error.fields().contains(
            "reason=FORBIDDEN_ATTRIBUTE"
        ));

        assertTrue(error.fields().contains(
            "detail=div:onclick"
        ));
    }

    @Test
    void reportsMissingResource() throws Exception {
        var error = diagnosticError(
            "<img src='missing.png'>"
        );

        assertTrue(error.fields().contains(
            "reason=MISSING_RESOURCE"
        ));

        assertTrue(error.fields().contains(
            "detail=missing.png"
        ));
    }

    @Test
    void reportsInvalidArchiveCode() {
        var file = upload(
            "ad.zip",
            "invalid archive".getBytes(StandardCharsets.UTF_8)
        );

        var error = assertThrows(
            AuthException.class,
            () -> service.save(id, universal, file)
        );

        assertEquals(
            "advertisement.packageInvalidArchive",
            error.code()
        );

        noWrite();
    }

    @Test
    void reportsInvalidCssFilename() {
        var error = assertThrows(
            AdvertisementPackageResourcePolicy.Diagnostic.class,
            () -> AdvertisementPackageResourcePolicy
                .validateResources(java.util.Map.of(
                    "index.html",
                    "<div>Banner</div>".getBytes(StandardCharsets.UTF_8),
                    "style.css",
                    "@import 'external.css';"
                        .getBytes(StandardCharsets.UTF_8)
                ))
        );

        assertTrue(error.fields().contains("file=style.css"));
        assertTrue(error.fields().contains("reason=INVALID_CSS"));
    }

    @Test
    void normalAuthErrorsKeepEmptyFields() {
        var error = new AuthException(
            org.springframework.http.HttpStatus.BAD_REQUEST,
            "request.invalid"
        );

        assertTrue(error.fields().isEmpty());
    }

    @Test
    void validPackageSaved() throws Exception {

        var result = service.save(
            id, universal, validUpload()
        );

        assertEquals(id, result.advertisementId());
        assertEquals(universal, result.locale());
        assertEquals(1, result.fileCount());
        assertTrue(result.archiveSizeBytes() > 0);
        assertTrue(result.expandedSizeBytes() > 0);

        verify(locks).lock("advertisement:" + id);
        verify(packages)
            .saveAndFlush(any(AdvertisementPackage.class));
    }

    @Test
    void sha256MatchesOriginalArchive() throws Exception {

        byte[] archive = validZip();

        String expected = HexFormat.of().formatHex(
            MessageDigest.getInstance("SHA-256")
                .digest(archive)
        );

        var result = service.save(
            id, universal, upload("ad.zip", archive)
        );

        assertEquals(expected, result.sha256());
        assertEquals(archive.length, result.archiveSizeBytes());
    }

    @Test
    void pausedAdvertisementCanBeEdited() throws Exception {

        ad.status = AdvertisementModel.Status.PAUSED;

        assertNotNull(service.save(
            id, universal, validUpload()
        ));
    }

    @Test
    void publishedAdvertisementRejected() throws Exception {

        ad.status = AdvertisementModel.Status.PUBLISHED;

        var file = validUpload();

        assertThrows(AuthException.class,
            () -> service.save(id, universal, file));

        noWrite();
    }

    @Test
    void archivedAdvertisementRejected() throws Exception {

        ad.status = AdvertisementModel.Status.ARCHIVED;

        var file = validUpload();

        assertThrows(AuthException.class,
            () -> service.save(id, universal, file));

        noWrite();
    }

    @Test
    void legacyPushAdvertisementRejected() throws Exception {

        when(dispatches.existsByAdvertisementId(id))
            .thenReturn(true);

        var file = validUpload();

        assertThrows(AuthException.class,
            () -> service.save(id, universal, file));

        noWrite();
    }

    @Test
    void unknownAdvertisementRejected() throws Exception {

        when(advertisements.findById(id))
            .thenReturn(Optional.empty());

        var file = validUpload();

        assertThrows(AuthException.class,
            () -> service.save(id, universal, file));

        noWrite();
    }

    @Test
    void missingDisplaySettingsRejected() throws Exception {

        when(settings.findById(id))
            .thenReturn(Optional.empty());

        var file = validUpload();

        assertThrows(AuthException.class,
            () -> service.save(id, universal, file));

        noWrite();
    }

    @Test
    void nullContentModeRejected() throws Exception {

        display.contentMode = null;

        var file = validUpload();

        assertThrows(AuthException.class,
            () -> service.save(id, universal, file));

        noWrite();
    }

    @Test
    void localizedModeRejectsUniversal()
            throws Exception {

        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        var file = validUpload();

        assertThrows(AuthException.class,
            () -> service.save(id, universal, file));

        noWrite();
    }

    @Test
    void universalModeRejectsUzbek()
            throws Exception {

        var file = validUpload();

        assertThrows(AuthException.class,
            () -> service.save(
                id,
                AdvertisementPackageId.LocaleSlot.UZ,
                file
            ));

        noWrite();
    }

    @Test
    void localizedModeAcceptsUzbek()
            throws Exception {

        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        var result = service.save(
            id,
            AdvertisementPackageId.LocaleSlot.UZ,
            validUpload()
        );

        assertEquals(
            AdvertisementPackageId.LocaleSlot.UZ,
            result.locale()
        );
    }

    @Test
    void localizedModeAcceptsRussian()
            throws Exception {

        display.contentMode =
            AdvertisementDisplaySettings.ContentMode.LOCALIZED;

        var result = service.save(
            id,
            AdvertisementPackageId.LocaleSlot.RU,
            validUpload()
        );

        assertEquals(
            AdvertisementPackageId.LocaleSlot.RU,
            result.locale()
        );
    }

    @Test
    void nullFileRejected() {

        assertThrows(AuthException.class,
            () -> service.save(id, universal, null));

        noWrite();
    }

    @Test
    void emptyArchiveRejected() {

        var file = upload("empty.zip", new byte[0]);

        assertThrows(AuthException.class,
            () -> service.save(id, universal, file));

        noWrite();
    }

    @Test
    void oversizedArchiveRejected() {

        var file = mock(
            org.springframework.web.multipart.MultipartFile.class
        );

        when(file.getSize()).thenReturn(31457281L);

        assertThrows(AuthException.class,
            () -> service.save(id, universal, file));

        noWrite();
    }

    @Test
    void invalidZipRejected() {

        var file = upload(
            "fake.zip",
            "not a zip".getBytes(StandardCharsets.UTF_8)
        );

        assertThrows(AuthException.class,
            () -> service.save(id, universal, file));

        noWrite();
    }

    @Test
    void incorrectExtensionRejected() throws Exception {

        var file = upload("ad.exe", validZip());

        assertThrows(AuthException.class,
            () -> service.save(id, universal, file));

        noWrite();
    }

    @Test
    void unsafeFilenameRejected() throws Exception {

        var file = upload("../ad.zip", validZip());

        assertThrows(AuthException.class,
            () -> service.save(id, universal, file));

        noWrite();
    }

    @Test
    void missingIndexRejected() throws Exception {

        var file = upload(
            "ad.zip",
            zip("style.css", "body { color: red; }")
        );

        assertThrows(AuthException.class,
            () -> service.save(id, universal, file));

        noWrite();
    }

    @Test
    void traversalEntryRejected() throws Exception {

        var file = upload(
            "ad.zip",
            zip("../index.html", "<html></html>")
        );

        assertThrows(AuthException.class,
            () -> service.save(id, universal, file));

        noWrite();
    }

    @Test
    void externalResourceRejected() throws Exception {

        var file = upload(
            "ad.zip",
            zip(
                "index.html",
                "<html><body><img "
                + "src=\"https://example.com/image.png\">"
                + "</body></html>"
            )
        );

        assertThrows(AuthException.class,
            () -> service.save(id, universal, file));

        noWrite();
    }

    @Test
    void replacementPreservesCreatedAt()
            throws Exception {

        byte[] original = validZip();

        var first = service.save(
            id, universal, upload("first.zip", original)
        );

        var entity = new AdvertisementPackage(
            new AdvertisementPackageId(id, universal),
            first.originalFilename(),
            original,
            first.expandedSizeBytes(),
            first.fileCount(),
            first.sha256(),
            first.createdAt()
        );

        when(packages.findById(
            new AdvertisementPackageId(id, universal)
        )).thenReturn(Optional.of(entity));

        var second = service.save(
            id, universal, upload("second.zip", original)
        );

        assertEquals(first.createdAt(), second.createdAt());
        assertEquals("second.zip", second.originalFilename());

        assertFalse(
            second.updatedAt().isBefore(first.createdAt())
        );
    }

    @Test
    void nullAdvertisementIdRejected()
            throws Exception {

        var file = validUpload();

        assertThrows(AuthException.class,
            () -> service.save(null, universal, file));

        noWrite();
    }

    @Test
    void nullLocaleRejected() throws Exception {

        var file = validUpload();

        assertThrows(AuthException.class,
            () -> service.save(id, null, file));

        noWrite();
    }
}