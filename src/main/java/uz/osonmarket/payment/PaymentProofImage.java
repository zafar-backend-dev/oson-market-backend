package uz.osonmarket.payment;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.zip.CRC32;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import uz.osonmarket.auth.api.AuthException;

record PaymentProofImage(byte[] bytes, byte[] sha256, String mimeType) {
    private static final int MAX_BYTES = 8 * 1024 * 1024;
    private static final int MAX_DIMENSION = 8192;
    private static final long MAX_PIXELS = 12_000_000;

    static PaymentProofImage read(MultipartFile file) {
        if (file.getSize() > MAX_BYTES) throw tooLarge();
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length > MAX_BYTES) throw tooLarge();
            String mime;
            if (matches(bytes, 0, "\u0089PNG\r\n\u001a\n")) {
                validatePng(bytes);
                mime = "image/png";
            } else if (matches(bytes, 0, "\u00ff\u00d8\u00ff")) {
                if (!matches(bytes, bytes.length - 2, "\u00ff\u00d9")) throw invalid();
                mime = "image/jpeg";
            } else if (matches(bytes, 0, "RIFF") && matches(bytes, 8, "WEBP")) {
                validateWebp(bytes);
                mime = "image/webp";
            } else {
                throw invalid();
            }
            decode(bytes);
            return new PaymentProofImage(bytes, MessageDigest.getInstance("SHA-256").digest(bytes), mime);
        } catch (IOException | IllegalArgumentException ignored) {
            throw invalid();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private static void decode(byte[] bytes) throws IOException {
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw invalid();
            var reader = readers.next();
            try {
                reader.setInput(input, true, true);
                dimensions(reader.getWidth(0), reader.getHeight(0));
                reader.addIIOReadWarningListener((source, warning) -> { throw invalid(); });
                if (reader.read(0) == null) throw invalid();
            } finally {
                reader.dispose();
            }
        }
    }

    private static void validatePng(byte[] bytes) {
        ByteBuffer png = ByteBuffer.wrap(bytes);
        int offset = 8;
        while (offset <= bytes.length - 12) {
            int length = png.getInt(offset);
            if (length < 0 || length > bytes.length - offset - 12) throw invalid();
            CRC32 crc = new CRC32();
            crc.update(bytes, offset + 4, length + 4);
            if (crc.getValue() != Integer.toUnsignedLong(png.getInt(offset + 8 + length))) throw invalid();
            if (matches(bytes, offset + 4, "acTL")) throw invalid();
            if (matches(bytes, offset + 4, "IEND")) {
                if (length == 0 && bytes.length == offset + 12) return;
                throw invalid();
            }
            offset += length + 12;
        }
        throw invalid();
    }

    private static void validateWebp(byte[] bytes) {
        ByteBuffer riff = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        if (riff.getInt(4) != bytes.length - 8) throw invalid();
        int offset = 12;
        int width = 0, height = 0, canvasWidth = 0, canvasHeight = 0;
        while (offset <= bytes.length - 8) {
            String chunk = new String(bytes, offset, 4, StandardCharsets.US_ASCII);
            int length = riff.getInt(offset + 4);
            int data = offset + 8;
            if (length < 0 || length > bytes.length - data) throw invalid();
            if ((length & 1) == 1 && (data + length == bytes.length || bytes[data + length] != 0)) throw invalid();
            switch (chunk) {
                case "VP8X" -> {
                    if (offset != 12 || length != 10 || (bytes[data] & 0x02) != 0) throw invalid();
                    canvasWidth = 1 + uint24(bytes, data + 4);
                    canvasHeight = 1 + uint24(bytes, data + 7);
                    dimensions(canvasWidth, canvasHeight);
                }
                case "VP8 " -> {
                    if (width != 0 || length < 11 || (bytes[data] & 1) != 0
                            || !matches(bytes, data + 3, "\u009d\u0001\u002a")
                            || (uint24(bytes, data) >>> 5) > length - 10) throw invalid();
                    width = riff.getShort(data + 6) & 0x3fff;
                    height = riff.getShort(data + 8) & 0x3fff;
                    dimensions(width, height);
                }
                case "VP8L" -> {
                    if (width != 0 || length < 6 || bytes[data] != 0x2f) throw invalid();
                    int header = riff.getInt(data + 1);
                    if ((header >>> 29) != 0) throw invalid();
                    width = 1 + (header & 0x3fff);
                    height = 1 + ((header >>> 14) & 0x3fff);
                    dimensions(width, height);
                }
                case "ANIM", "ANMF" -> throw invalid();
                default -> { /* Static image metadata is retained unchanged. */ }
            }
            offset = data + length + (length & 1);
        }
        if (offset != bytes.length || width == 0
                || (canvasWidth != 0 && (canvasWidth != width || canvasHeight != height))) throw invalid();
    }

    private static int uint24(byte[] data, int offset) {
        return (data[offset] & 255) | ((data[offset + 1] & 255) << 8) | ((data[offset + 2] & 255) << 16);
    }

    private static boolean matches(byte[] bytes, int offset, String signature) {
        if (offset < 0 || signature.length() > bytes.length - offset) return false;
        for (int i = 0; i < signature.length(); i++) {
            if ((bytes[offset + i] & 255) != signature.charAt(i)) return false;
        }
        return true;
    }

    private static void dimensions(int width, int height) {
        if (width < 1 || height < 1 || width > MAX_DIMENSION || height > MAX_DIMENSION
                || (long) width * height > MAX_PIXELS) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "payment.proof.dimensions");
        }
    }

    private static AuthException invalid() {
        return new AuthException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "payment.proof.invalid");
    }

    private static AuthException tooLarge() {
        return new AuthException(HttpStatus.PAYLOAD_TOO_LARGE, "payment.proof.size");
    }
}
