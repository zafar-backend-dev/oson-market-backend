package uz.osonmarket.advertising.admin;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AdvertisementPackageFilePolicyTest {

    private byte[] text(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private byte[] image(String format) throws Exception {
        var output = new ByteArrayOutputStream();

        assertTrue(ImageIO.write(
            new BufferedImage(
                32, 32, BufferedImage.TYPE_INT_RGB
            ),
            format,
            output
        ));

        return output.toByteArray();
    }

    @Test
    void acceptsHtml() {
        assertDoesNotThrow(() ->
            AdvertisementPackageFilePolicy.validateFile(
                "index.html", text("<div>Banner</div>")
            ));
    }

    @Test
    void acceptsCss() {
        assertDoesNotThrow(() ->
            AdvertisementPackageFilePolicy.validateFile(
                "style.css", text("body{margin:0}")
            ));
    }

    @Test
    void acceptsJsAsTextOnly() {
        assertDoesNotThrow(() ->
            AdvertisementPackageFilePolicy.validateFile(
                "script.js", text("const value = 1;")
            ));
    }

    @Test
    void acceptsPng() throws Exception {
        byte[] data = image("PNG");

        assertDoesNotThrow(() ->
            AdvertisementPackageFilePolicy.validateFile(
                "banner.png", data
            ));
    }

    @Test
    void acceptsJpeg() throws Exception {
        byte[] data = image("JPEG");

        assertDoesNotThrow(() ->
            AdvertisementPackageFilePolicy.validateFile(
                "banner.jpg", data
            ));
    }

    @Test
    void rejectsFakeImage() {
        assertThrows(IllegalArgumentException.class, () ->
            AdvertisementPackageFilePolicy.validateFile(
                "banner.png", text("<script>alert(1)</script>")
            ));
    }

    @Test
    void rejectsWrongImageExtension() throws Exception {
        byte[] data = image("PNG");

        assertThrows(IllegalArgumentException.class, () ->
            AdvertisementPackageFilePolicy.validateFile(
                "banner.jpg", data
            ));
    }

    @Test
    void rejectsFakeVideo() {
        assertThrows(IllegalArgumentException.class, () ->
            AdvertisementPackageFilePolicy.validateFile(
                "banner.mp4", text("fake video")
            ));
    }

    @Test
    void rejectsUnsupportedWebp() {
        assertThrows(IllegalArgumentException.class, () ->
            AdvertisementPackageFilePolicy.validateFile(
                "banner.webp", text("RIFF")
            ));
    }

    @Test
    void rejectsInvalidUtf8() {
        assertThrows(IllegalArgumentException.class, () ->
            AdvertisementPackageFilePolicy.validateFile(
                "index.html", new byte[]{(byte) 0xff}
            ));
    }

    @Test
    void rejectsNullCharacter() {
        assertThrows(IllegalArgumentException.class, () ->
            AdvertisementPackageFilePolicy.validateFile(
                "style.css", new byte[]{65, 0, 66}
            ));
    }

    @Test
    void rejectsOversizedCss() {
        assertThrows(IllegalArgumentException.class, () ->
            AdvertisementPackageFilePolicy.validateFile(
                "style.css", new byte[65537]
            ));
    }

    @Test
    void rejectsUnsupportedExtension() {
        assertThrows(IllegalArgumentException.class, () ->
            AdvertisementPackageFilePolicy.validateFile(
                "program.exe", text("program")
            ));
    }

    @Test
    void rejectsEmptyFile() {
        assertThrows(IllegalArgumentException.class, () ->
            AdvertisementPackageFilePolicy.validateFile(
                "index.html", new byte[0]
            ));
    }

    @Test
    void validatesCompleteArchive() throws Exception {
        var output = new ByteArrayOutputStream();

        try (var zip = new ZipOutputStream(output)) {
            zip.putNextEntry(new ZipEntry("index.html"));
            zip.write(text("<div>Banner</div>"));
            zip.closeEntry();

            zip.putNextEntry(new ZipEntry("style.css"));
            zip.write(text("body{margin:0}"));
            zip.closeEntry();

            zip.putNextEntry(new ZipEntry("banner.png"));
            zip.write(image("PNG"));
            zip.closeEntry();
        }

        assertDoesNotThrow(() ->
            AdvertisementPackageFilePolicy.validateArchive(
                output.toByteArray()
            ));
    }
}