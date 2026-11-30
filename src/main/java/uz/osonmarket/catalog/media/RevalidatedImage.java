package uz.osonmarket.catalog.media;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.context.request.WebRequest;

public final class RevalidatedImage {
    private RevalidatedImage() {}

    public static ResponseEntity<byte[]> publicPng(byte[] bytes, WebRequest request) {
        try {
            String etag = "\"" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)) + "\"";
            var cache = CacheControl.noCache().cachePublic();
            if (request.checkNotModified(etag)) {
                return ResponseEntity.status(HttpStatus.NOT_MODIFIED).cacheControl(cache).eTag(etag).build();
            }
            return ResponseEntity.ok().cacheControl(cache).eTag(etag).contentType(MediaType.IMAGE_PNG).body(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
