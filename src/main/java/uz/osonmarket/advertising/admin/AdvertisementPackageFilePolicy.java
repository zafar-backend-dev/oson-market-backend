package uz.osonmarket.advertising.admin;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.CharacterCodingException;
import java.util.Locale;
import java.util.Map;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

final class AdvertisementPackageFilePolicy {

    private static final int KIB = 1024;
    private static final int MIB = 1024 * KIB;

    private AdvertisementPackageFilePolicy() {}

    static void validateArchive(byte[] archive) {
        Map<String, byte[]> files =
            AdvertisementPackageReader.read(archive);

        for (var file : files.entrySet()) {
            validateFile(file.getKey(), file.getValue());
        }
    }

    static void validateFile(String name, byte[] bytes) {

        if (name == null || bytes == null
                || bytes.length == 0) {
            throw invalid();
        }

        int dot = name.lastIndexOf('.');

        if (dot < 0) {
            throw invalid();
        }

        String extension = name.substring(dot + 1)
            .toLowerCase(Locale.ROOT);

        switch (extension) {
            case "html" -> validateText(bytes, 256 * KIB);
            case "css" -> validateText(bytes, 64 * KIB);
            case "js" -> validateText(bytes, 256 * KIB);
            case "png" -> validateImage(bytes, "PNG");
            case "jpg", "jpeg" ->
                validateImage(bytes, "JPEG");
            case "mp4" -> validateVideo(bytes);

            // WEBP requires a verified decoder.
            default -> throw invalid();
        }
    }

    private static void validateText(
            byte[] bytes, int limit) {

        if (bytes.length > limit) {
            throw invalid();
        }

        try {
            String text = StandardCharsets.UTF_8
                .newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString();

            if (text.isBlank()
                    || text.codePoints().anyMatch(c ->
                        Character.isISOControl(c)
                        && c != 9 && c != 10 && c != 13)) {
                throw invalid();
            }

        } catch (CharacterCodingException ex) {
            throw invalid();
        }
    }

    private static void validateImage(
            byte[] bytes, String expectedFormat) {

        if (bytes.length > 10 * MIB) {
            throw invalid();
        }

        try (var input = new MemoryCacheImageInputStream(
                new ByteArrayInputStream(bytes))) {

            var readers = ImageIO.getImageReaders(input);

            if (!readers.hasNext()) {
                throw invalid();
            }

            var reader = readers.next();

            try {
                reader.setInput(input, true, true);

                if (!expectedFormat.equalsIgnoreCase(
                        reader.getFormatName())) {
                    throw invalid();
                }

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if (width <= 0 || height <= 0
                        || width > 12000
                        || height > 12000
                        || (long) width * height > 24000000L) {
                    throw invalid();
                }

                var image = reader.read(0);

                if (image == null) {
                    throw invalid();
                }

                image.flush();

            } finally {
                reader.dispose();
            }

        } catch (IOException | RuntimeException ex) {
            throw invalid();
        }
    }

    private static void validateVideo(byte[] bytes) {

        if (bytes.length > 25 * MIB) {
            throw invalid();
        }

        ByteBuffer boxes = ByteBuffer.wrap(bytes);

        boolean movie = false;
        boolean media = false;

        for (int offset = 0; offset < bytes.length;) {

            if (bytes.length - offset < 8) {
                throw invalid();
            }

            long size = Integer.toUnsignedLong(
                boxes.getInt(offset)
            );

            int type = boxes.getInt(offset + 4);
            int header = 8;

            if (size == 1) {
                if (bytes.length - offset < 16) {
                    throw invalid();
                }

                size = boxes.getLong(offset + 8);
                header = 16;

            } else if (size == 0) {
                size = bytes.length - offset;
            }

            if (size < header
                    || size > bytes.length - offset) {
                throw invalid();
            }

            if (offset == 0
                    && (type != 0x66747970
                        || size < header + 8)) {
                throw invalid();
            }

            if (type == 0x6d6f6f76 && size > header) {
                movie = true;
            }

            if (type == 0x6d646174 && size > header) {
                media = true;
            }

            offset += (int) size;
        }

        if (!movie || !media) {
            throw invalid();
        }
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException(
            "Invalid advertisement package file"
        );
    }
}