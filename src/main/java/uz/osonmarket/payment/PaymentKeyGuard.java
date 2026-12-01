package uz.osonmarket.payment;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import uz.osonmarket.auth.api.AuthException;

@Component
class PaymentKeyGuard {
    private final JdbcTemplate db;

    PaymentKeyGuard(JdbcTemplate db) {
        this.db = db;
    }

    void require(String purpose, byte[] verifier, Runnable verifyLegacy, boolean write, String errorCode) {
        byte[] stored = lookup(purpose);
        if (stored == null && write) {
            verifyLegacy.run();
            db.update("""
                    INSERT INTO payment_crypto_key_checks (purpose, verifier) VALUES (?, ?)
                    ON CONFLICT (purpose) DO NOTHING
                    """, purpose, verifier);
            stored = lookup(purpose);
        }
        if (stored != null && !MessageDigest.isEqual(stored, verifier)) {
            throw unavailable(errorCode);
        }
    }

    private byte[] lookup(String purpose) {
        return db.query("SELECT verifier FROM payment_crypto_key_checks WHERE purpose = ?",
                rs -> rs.next() ? rs.getBytes(1) : null, purpose);
    }

    void verifyLegacyProof(java.util.function.BiConsumer<UUID, byte[]> verify) {
        db.query("""
                SELECT payment_id, ciphertext FROM (
                    (SELECT payment_id, encrypted_content AS ciphertext FROM payment_proofs
                     WHERE encrypted_content IS NOT NULL LIMIT 1)
                    UNION ALL
                    (SELECT payment_id, encrypted_bank_reference FROM payment_transactions
                     WHERE encrypted_bank_reference IS NOT NULL LIMIT 1)
                ) examples
                """, rs -> {
            while (rs.next()) verify.accept(rs.getObject(1, UUID.class), rs.getBytes(2));
            return null;
        });
    }

    void verifyLegacyCard(java.util.function.Consumer<PaymentBankCard> verify) {
        db.query("""
                SELECT pan_ciphertext, pan_nonce, pan_hmac, key_version FROM payment_bank_cards LIMIT 1
                """, rs -> {
            if (rs.next()) {
                var card = new PaymentBankCard();
                card.panCiphertext = rs.getBytes(1);
                card.panNonce = rs.getBytes(2);
                card.panHmac = rs.getBytes(3);
                card.keyVersion = rs.getInt(4);
                verify.accept(card);
            }
            return null;
        });
    }

    static byte[] verifier(int version, SecretKey... keys) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(java.nio.ByteBuffer.allocate(4).putInt(version).array());
            for (SecretKey key : keys) digest.update(key.getEncoded());
            return digest.digest();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }

    static AuthException unavailable(String message) {
        return new AuthException(HttpStatus.SERVICE_UNAVAILABLE, message);
    }
}
