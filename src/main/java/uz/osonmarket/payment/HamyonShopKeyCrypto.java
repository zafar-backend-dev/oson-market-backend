package uz.osonmarket.payment;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import uz.osonmarket.auth.api.AuthException;

@Component
class HamyonShopKeyCrypto {
    private static final byte FORMAT_VERSION = 1;
    private static final int NONCE_LENGTH = 12;
    private static final int TAG_BITS = 128;
    private final SecureRandom random = new SecureRandom();
    private final SecretKeySpec key;

    HamyonShopKeyCrypto(@Value("${HAMYON_SHOP_KEY_AES_KEY:}") String configuredKey) {
        this.key = decode(configuredKey);
    }

    byte[] encrypt(String shopId, String shopKey) {
        byte[] plaintext = shopKey.getBytes(StandardCharsets.UTF_8);
        try {
            return encrypt(shopId, plaintext);
        } finally {
            Arrays.fill(plaintext, (byte) 0);
        }
    }

    byte[] rebind(String oldShopId, String newShopId, byte[] encrypted) {
        byte[] plaintext = decrypt(oldShopId, encrypted);
        try {
            return encrypt(newShopId, plaintext);
        } finally {
            Arrays.fill(plaintext, (byte) 0);
        }
    }

    boolean canRead(String shopId, byte[] encrypted) {
        try {
            Arrays.fill(decrypt(shopId, encrypted), (byte) 0);
            return true;
        } catch (AuthException ignored) {
            return false;
        }
    }

    private byte[] encrypt(String shopId, byte[] plaintext) {
        if (key == null) throw unavailable();
        byte[] nonce = new byte[NONCE_LENGTH];
        random.nextBytes(nonce);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, nonce));
            cipher.updateAAD(shopId.getBytes(StandardCharsets.UTF_8));
            byte[] ciphertext = cipher.doFinal(plaintext);
            return ByteBuffer.allocate(1 + nonce.length + ciphertext.length)
                    .put(FORMAT_VERSION).put(nonce).put(ciphertext).array();
        } catch (GeneralSecurityException ignored) {
            throw unavailable();
        }
    }

    byte[] decrypt(String shopId, byte[] encrypted) {
        int headerLength = 1 + NONCE_LENGTH;
        if (key == null || encrypted.length <= headerLength + TAG_BITS / 8 || encrypted[0] != FORMAT_VERSION) {
            throw unavailable();
        }
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, encrypted, 1, NONCE_LENGTH));
            cipher.updateAAD(shopId.getBytes(StandardCharsets.UTF_8));
            return cipher.doFinal(encrypted, headerLength, encrypted.length - headerLength);
        } catch (GeneralSecurityException ignored) {
            throw unavailable();
        }
    }

    private static AuthException unavailable() {
        return new AuthException(HttpStatus.SERVICE_UNAVAILABLE, "payment.hamyon.cryptoUnavailable");
    }

    private static SecretKeySpec decode(String configuredKey) {
        try {
            byte[] decoded = Base64.getDecoder().decode(configuredKey);
            return decoded.length == 32 ? new SecretKeySpec(decoded, "AES") : null;
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
