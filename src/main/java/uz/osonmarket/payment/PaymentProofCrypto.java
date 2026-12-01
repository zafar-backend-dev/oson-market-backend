package uz.osonmarket.payment;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class PaymentProofCrypto {
    private static final int NONCE_BYTES = 12;
    private static final byte VERSION = 1;
    private static final String KEY_ERROR = "payment.proof.crypto";
    private final PaymentKeyGuard guard;
    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    PaymentProofCrypto(@Value("${PAYMENT_PROOF_AES_KEY:}") String configured, PaymentKeyGuard guard) {
        key = decode(configured);
        this.guard = guard;
    }

    byte[] encryptReceipt(UUID transactionId, byte[] bytes) {
        return encrypt(transactionId, bytes, (byte) 2);
    }

    byte[] decryptReceipt(UUID transactionId, byte[] bytes) {
        requireKey(false);
        return decryptStored(transactionId, bytes, (byte) 2);
    }

    byte[] encrypt(UUID paymentId, byte[] original) {
        return encrypt(paymentId, original, VERSION);
    }

    private byte[] encrypt(UUID paymentId, byte[] original, byte format) {
        requireKey(true);
        byte[] nonce = new byte[NONCE_BYTES];
        random.nextBytes(nonce);
        byte[] ciphertext = crypt(Cipher.ENCRYPT_MODE, paymentId, nonce, original, format);
        return ByteBuffer.allocate(1 + nonce.length + ciphertext.length)
                .put(format).put(nonce).put(ciphertext).array();
    }

    byte[] decrypt(UUID paymentId, byte[] envelope) {
        requireKey(false);
        return decryptStored(paymentId, envelope);
    }

    private byte[] decryptStored(UUID paymentId, byte[] envelope) {
        return decryptStored(paymentId, envelope, VERSION);
    }

    private byte[] decryptStored(UUID paymentId, byte[] envelope, byte format) {
        if (envelope.length < 1 + NONCE_BYTES + 16 || envelope[0] != format) {
            throw PaymentKeyGuard.unavailable(KEY_ERROR);
        }
        ByteBuffer stored = ByteBuffer.wrap(envelope);
        stored.get();
        byte[] nonce = new byte[NONCE_BYTES];
        stored.get(nonce);
        byte[] ciphertext = new byte[stored.remaining()];
        stored.get(ciphertext);
        return crypt(Cipher.DECRYPT_MODE, paymentId, nonce, ciphertext, format);
    }

    private byte[] crypt(int mode, UUID paymentId, byte[] nonce, byte[] input, byte format) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(mode, key, new GCMParameterSpec(128, nonce));
            cipher.updateAAD(ByteBuffer.allocate(17).put(format)
                    .putLong(paymentId.getMostSignificantBits()).putLong(paymentId.getLeastSignificantBits()).array());
            return cipher.doFinal(input);
        } catch (GeneralSecurityException ignored) {
            throw PaymentKeyGuard.unavailable(KEY_ERROR);
        }
    }

    private void requireKey(boolean write) {
        if (key == null) throw PaymentKeyGuard.unavailable(KEY_ERROR);
        guard.require("payment-proofs", PaymentKeyGuard.verifier(VERSION, key),
                () -> guard.verifyLegacyProof(this::decryptStored), write, KEY_ERROR);
    }

    private static SecretKeySpec decode(String configured) {
        try {
            byte[] bytes = Base64.getDecoder().decode(configured);
            if (bytes.length == 32) return new SecretKeySpec(bytes, "AES");
        } catch (IllegalArgumentException ignored) {
            // Keep configuration values out of exception diagnostics.
        }
        return null;
    }
}
