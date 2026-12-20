package uz.osonmarket.advertising.admin;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.*;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdvertisementPackageReaderTest {

    private byte[] archive(String... names)
            throws IOException {

        var output = new ByteArrayOutputStream();

        try (var zip = new ZipOutputStream(output)) {

            for (String name : names) {
                zip.putNextEntry(new ZipEntry(name));

                if (!name.endsWith("/")) {
                    zip.write("test content".getBytes(
                        StandardCharsets.UTF_8
                    ));
                }

                zip.closeEntry();
            }
        }

        return output.toByteArray();
    }

    @Test
    void acceptsBasicPackage() throws Exception {
        var result = AdvertisementPackageReader.read(
            archive("index.html", "style.css")
        );

        assertEquals(2, result.size());
    }

    @Test
    void acceptsNestedAssets() throws Exception {
        var result = AdvertisementPackageReader.read(
            archive(
                "index.html",
                "assets/",
                "assets/banner.png",
                "assets/video.mp4",
                "scripts/main.js"
            )
        );

        assertEquals(4, result.size());
    }

    @Test
    void rejectsMissingIndex() throws Exception {
        byte[] data = archive("style.css");

        assertThrows(IllegalArgumentException.class,
            () -> AdvertisementPackageReader.read(data));
    }

    @Test
    void rejectsTraversal() throws Exception {
        byte[] data = archive(
            "index.html", "../secret.txt"
        );

        assertThrows(IllegalArgumentException.class,
            () -> AdvertisementPackageReader.read(data));
    }

    @Test
    void rejectsNestedTraversal() throws Exception {
        byte[] data = archive(
            "index.html", "assets/../image.png"
        );

        assertThrows(IllegalArgumentException.class,
            () -> AdvertisementPackageReader.read(data));
    }

    @Test
    void rejectsAbsolutePath() throws Exception {
        byte[] data = archive(
            "index.html", "/image.png"
        );

        assertThrows(IllegalArgumentException.class,
            () -> AdvertisementPackageReader.read(data));
    }

    @Test
    void rejectsWindowsPath() throws Exception {
        byte[] data = archive(
            "index.html", "C:\\image.png"
        );

        assertThrows(IllegalArgumentException.class,
            () -> AdvertisementPackageReader.read(data));
    }

    @Test
    void rejectsExecutable() throws Exception {
        byte[] data = archive(
            "index.html", "program.exe"
        );

        assertThrows(IllegalArgumentException.class,
            () -> AdvertisementPackageReader.read(data));
    }

    @Test
    void rejectsNestedArchive() throws Exception {
        byte[] data = archive(
            "index.html", "nested.zip"
        );

        assertThrows(IllegalArgumentException.class,
            () -> AdvertisementPackageReader.read(data));
    }

    @Test
    void rejectsCaseInsensitiveDuplicate() throws Exception {
        byte[] data = archive(
            "index.html", "image.png", "IMAGE.png"
        );

        assertThrows(IllegalArgumentException.class,
            () -> AdvertisementPackageReader.read(data));
    }

    @Test
    void rejectsReservedName() throws Exception {
        byte[] data = archive(
            "index.html", "CON.png"
        );

        assertThrows(IllegalArgumentException.class,
            () -> AdvertisementPackageReader.read(data));
    }

    @Test
    void rejectsTooManyEntries() throws Exception {

        String[] names = new String[101];
        names[0] = "index.html";

        for (int i = 1; i < names.length; i++) {
            names[i] = "file" + i + ".css";
        }

        byte[] data = archive(names);

        assertThrows(IllegalArgumentException.class,
            () -> AdvertisementPackageReader.read(data));
    }

    @Test
    void rejectsOversizedArchive() {
        byte[] data = new byte[30 * 1024 * 1024 + 1];

        assertThrows(IllegalArgumentException.class,
            () -> AdvertisementPackageReader.read(data));
    }

    @Test
    void rejectsOversizedExpandedFile() throws Exception {

        var output = new ByteArrayOutputStream();

        try (var zip = new ZipOutputStream(output)) {

            zip.putNextEntry(new ZipEntry("index.html"));
            zip.write(65);
            zip.closeEntry();

            zip.putNextEntry(new ZipEntry("large.mp4"));

            byte[] block = new byte[1024 * 1024];

            for (int i = 0; i < 26; i++) {
                zip.write(block);
            }

            zip.closeEntry();
        }

        assertThrows(IllegalArgumentException.class,
            () -> AdvertisementPackageReader.read(
                output.toByteArray()
            ));
    }

    @Test
    void rejectsInvalidArchive() {
        assertThrows(IllegalArgumentException.class,
            () -> AdvertisementPackageReader.read(
                new byte[]{1, 2, 3}
            ));
    }

    @Test
    void rejectsNullArchive() {
        assertThrows(IllegalArgumentException.class,
            () -> AdvertisementPackageReader.read(null));
    }
}