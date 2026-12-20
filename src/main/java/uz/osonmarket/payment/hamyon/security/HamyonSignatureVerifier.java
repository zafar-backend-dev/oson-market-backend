package uz.osonmarket.payment.hamyon.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class HamyonSignatureVerifier {

    private HamyonSignatureVerifier() {}

    public static boolean verify(
            String shopId,
            String paymentId,
            String rawAmount,
            byte[] shopKey,
            String signature) {

        if (shopId == null || shopId.isBlank()
                || paymentId == null || paymentId.isBlank()
                || rawAmount == null
                || !rawAmount.matches("[0-9]{1,17}(\\.[0-9]{1,2})?")
                || shopKey == null || shopKey.length == 0
                || signature == null
                || !signature.matches("[a-fA-F0-9]{32}")) {
            return false;
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");

            digest.update(shopId.getBytes(StandardCharsets.UTF_8));
            digest.update(paymentId.getBytes(StandardCharsets.UTF_8));
            digest.update(rawAmount.getBytes(StandardCharsets.UTF_8));
            digest.update(shopKey);

            byte[] expected = digest.digest();
            byte[] received = HexFormat.of().parseHex(signature);

            return MessageDigest.isEqual(expected, received);

        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(
                    "Signature verification unavailable", ex);
        }
    }
}