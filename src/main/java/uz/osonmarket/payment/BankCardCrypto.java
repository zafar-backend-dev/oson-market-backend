package uz.osonmarket.payment;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import uz.osonmarket.auth.api.AuthException;

@Component
class BankCardCrypto {
    private static final String KEY_ERROR = "payment.card.crypto.unavailable";
    private final PaymentKeyGuard guard;
    private final SecretKeySpec encryptionKey;
    private final SecretKeySpec digestKey;
    private final int version;
    private final SecureRandom random = new SecureRandom();

    BankCardCrypto(@Value("${PAYMENT_CARD_AES_KEY:}") String aes,
                   @Value("${PAYMENT_CARD_HMAC_KEY:}") String hmac,
                   @Value("${PAYMENT_CARD_KEY_VERSION:1}") String configuredVersion,
                   PaymentKeyGuard guard) {
        this.guard = guard;
        int parsedVersion = parseVersion(configuredVersion);
        byte[] encryption = decode(aes);
        byte[] digest = decode(hmac);
        if (parsedVersion < 1 || encryption == null || digest == null || MessageDigest.isEqual(encryption, digest)) {
            encryptionKey = null;
            digestKey = null;
        } else {
            encryptionKey = new SecretKeySpec(encryption, "AES");
            digestKey = new SecretKeySpec(digest, "HmacSHA256");
        }
        this.version = parsedVersion;
    }

    byte[] fingerprint(String number) {
        requireKey(true);
        return digest(number);
    }

    byte[] bankReferenceFingerprint(String reference) {
        requireKey(true);
        return digest("bank-reference:" + reference);
    }

    private byte[] digest(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(digestKey);
            return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ignored) {
            throw new AuthException(HttpStatus.INTERNAL_SERVER_ERROR, "payment.card.crypto.unavailable");
        }
    }

    void encrypt(PaymentBankCard card, String number) {
        requireKey(true);
        try {
            byte[] nonce = new byte[12];
            random.nextBytes(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, encryptionKey, new GCMParameterSpec(128, nonce));
            card.panCiphertext = cipher.doFinal(number.getBytes(StandardCharsets.US_ASCII));
            card.panNonce = nonce;
            card.keyVersion = version;
            card.panLast4 = number.substring(number.length() - 4);
        } catch (GeneralSecurityException ignored) {
            throw new AuthException(HttpStatus.INTERNAL_SERVER_ERROR, "payment.card.crypto.unavailable");
        }
    }

    String decrypt(PaymentBankCard card) {
        requireKey(false);
        return decryptStored(card);
    }

    private String decryptStored(PaymentBankCard card) {
        if (card.keyVersion != version) throw PaymentKeyGuard.unavailable(KEY_ERROR);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, encryptionKey, new GCMParameterSpec(128, card.panNonce));
            return new String(cipher.doFinal(card.panCiphertext), StandardCharsets.US_ASCII);
        } catch (GeneralSecurityException ignored) {
            throw PaymentKeyGuard.unavailable(KEY_ERROR);
        }
    }

    private void requireKey(boolean write) {
        if (encryptionKey == null) throw PaymentKeyGuard.unavailable(KEY_ERROR);
        guard.require("bank-cards", PaymentKeyGuard.verifier(version, encryptionKey, digestKey),
                () -> guard.verifyLegacyCard(card -> {
                    if (!MessageDigest.isEqual(card.panHmac, digest(decryptStored(card)))) {
                        throw PaymentKeyGuard.unavailable(KEY_ERROR);
                    }
                }), write, KEY_ERROR);
    }

    private static int parseVersion(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private static byte[] decode(String value) {
        try {
            byte[] bytes = Base64.getDecoder().decode(value);
            if (bytes.length == 32) return bytes;
        } catch (IllegalArgumentException ignored) {
            // Fail without including the configured value in diagnostics.
        }
        return null;
    }
}
