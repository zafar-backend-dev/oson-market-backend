package uz.osonmarket.catalog.media;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.UUID;
import java.util.function.Supplier;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.springframework.stereotype.Component;

@Component
public class ProductImageVariants {
    private static final long CACHE_BYTES = 24L * 1024 * 1024;
    private final LinkedHashMap<String, byte[]> cache = new LinkedHashMap<>(32, 0.75f, true);
    private long cachedBytes;

    public byte[] webp(UUID mediaId, int width, Supplier<byte[]> original) throws IOException {
        String key = mediaId + ":" + width;
        synchronized (cache) {
            byte[] cached = cache.get(key);
            if (cached != null) return cached;
        }
        byte[] encoded = encode(original.get(), width);
        synchronized (cache) {
            byte[] existing = cache.get(key);
            if (existing != null) return existing;
            if (encoded.length <= CACHE_BYTES) {
                cache.put(key, encoded);
                cachedBytes += encoded.length;
                var entries = cache.values().iterator();
                while (cachedBytes > CACHE_BYTES) {
                    cachedBytes -= entries.next().length;
                    entries.remove();
                }
            }
        }
        return encoded;
    }

    static byte[] encode(byte[] bytes, int width) throws IOException {
        BufferedImage input = ImageIO.read(new ByteArrayInputStream(bytes));
        if (input == null) throw new IOException("Invalid stored product image");
        double scale = Math.min(1d, (double) width / Math.max(input.getWidth(), input.getHeight()));
        BufferedImage output = new BufferedImage(Math.max(1, (int) Math.round(input.getWidth() * scale)),
                Math.max(1, (int) Math.round(input.getHeight() * scale)),
                input.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = output.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.drawImage(input, 0, 0, output.getWidth(), output.getHeight(), null);
        } finally {
            graphics.dispose();
        }
        var writers = ImageIO.getImageWritersByFormatName("webp");
        if (!writers.hasNext()) throw new IOException("WebP encoder unavailable");
        var writer = writers.next();
        var buffer = new ByteArrayOutputStream();
        try (var stream = new MemoryCacheImageOutputStream(buffer)) {
            writer.setOutput(stream);
            var params = writer.getDefaultWriteParam();
            params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            params.setCompressionType("Lossy");
            params.setCompressionQuality(width <= 480 ? 0.79f : 0.88f);
            writer.write(null, new IIOImage(output, null, null), params);
        } finally {
            writer.dispose();
        }
        return buffer.toByteArray();
    }
}
