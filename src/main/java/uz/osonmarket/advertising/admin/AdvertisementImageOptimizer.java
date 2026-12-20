package uz.osonmarket.advertising.admin;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;

import uz.osonmarket.auth.api.AuthException;

final class AdvertisementImageOptimizer {

    private static final long MAX_INPUT =
        10L * 1024 * 1024;

    private static final int MAX_OUTPUT =
        2 * 1024 * 1024;

    private static final long MAX_PIXELS =
        24_000_000L;

    private static final int MAX_DIMENSION = 2400;

    private AdvertisementImageOptimizer() {}

    static byte[] optimize(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw invalid();
        }

        if (file.getSize() > MAX_INPUT) {
            throw new AuthException(
                HttpStatus.PAYLOAD_TOO_LARGE,
                "profile.avatar.size"
            );
        }

        try (
            var input = new MemoryCacheImageInputStream(
                new ByteArrayInputStream(file.getBytes())
            )
        ) {

            var readers = ImageIO.getImageReaders(input);

            if (!readers.hasNext()) {
                throw invalid();
            }

            var reader = readers.next();

            try {
                reader.setInput(input, true, true);

                String format = reader.getFormatName()
                    .toUpperCase(Locale.ROOT);

                if (!format.equals("JPEG")
                    && !format.equals("PNG")) {
                    throw invalid();
                }

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if (width <= 0 || height <= 0
                    || (long) width * height > MAX_PIXELS
                    || width > 12000 || height > 12000) {

                    throw new AuthException(
                        HttpStatus.BAD_REQUEST,
                        "profile.avatar.dimensions"
                    );
                }

                BufferedImage source = reader.read(0);

                if (source == null) {
                    throw invalid();
                }

                double scale = Math.min(
                    1.0,
                    (double) MAX_DIMENSION /
                        Math.max(width, height)
                );

                int targetWidth = Math.max(
                    1, (int) Math.round(width * scale)
                );

                int targetHeight = Math.max(
                    1, (int) Math.round(height * scale)
                );

                for (int attempt = 0; attempt < 20; attempt++) {

                    BufferedImage result = new BufferedImage(
                        targetWidth,
                        targetHeight,
                        source.getColorModel().hasAlpha()
                            ? BufferedImage.TYPE_INT_ARGB
                            : BufferedImage.TYPE_INT_RGB
                    );

                    Graphics2D graphics =
                        result.createGraphics();

                    try {
                        graphics.setRenderingHint(
                            RenderingHints.KEY_INTERPOLATION,
                            RenderingHints.VALUE_INTERPOLATION_BICUBIC
                        );

                        graphics.drawImage(
                            source,
                            0,
                            0,
                            targetWidth,
                            targetHeight,
                            null
                        );
                    } finally {
                        graphics.dispose();
                    }

                    var output = new ByteArrayOutputStream();

                    boolean written = ImageIO.write(
                        result,
                        "PNG",
                        output
                    );

                    result.flush();

                    if (!written) {
                        throw invalid();
                    }

                    if (output.size() <= MAX_OUTPUT) {
                        return output.toByteArray();
                    }

                    targetWidth = Math.max(
                        1, (int) (targetWidth * 0.85)
                    );

                    targetHeight = Math.max(
                        1, (int) (targetHeight * 0.85)
                    );
                }

                throw new AuthException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "profile.avatar.size"
                );

            } finally {
                reader.dispose();
            }

        } catch (IOException | IllegalArgumentException ex) {
            throw invalid();
        }
    }

    private static AuthException invalid() {
        return new AuthException(
            HttpStatus.BAD_REQUEST,
            "advertisement.invalidMedia"
        );
    }
}