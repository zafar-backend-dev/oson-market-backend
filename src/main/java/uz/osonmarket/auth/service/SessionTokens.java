package uz.osonmarket.auth.service;

import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.domain.identity.RefreshToken;
import uz.osonmarket.domain.identity.User;

@Service
public class SessionTokens {
    private final SecureRandom random = new SecureRandom();
    private final EntityManager em;
    private final AccessTokens access;
    private final AccountSecurityNotices notices;
    private final long ttl;
    private final uz.osonmarket.recovery.DeletionLedger ledger;

    public SessionTokens(EntityManager em, AccessTokens access, @Value("${jwt.refresh-ttl-seconds}") long ttl,
                         uz.osonmarket.recovery.DeletionLedger ledger, AccountSecurityNotices notices) {
        this.em = em;
        this.access = access;
        this.notices = notices;
        this.ttl = ttl;
        this.ledger = ledger;
    }

    @Transactional
    public AccessTokens.Token issue(User user, boolean registration) {
        if (ledger.contains(user.getId())) throw new AuthException(HttpStatus.UNAUTHORIZED, "auth.session.expired");
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        var stored = new RefreshToken();
        stored.setUser(user);
        stored.setTokenHash(hash(secret));
        stored.setExpiresAt(Instant.now().plusSeconds(ttl));
        em.persist(stored);
        var token = access.issue(user, stored.getId());
        if ("USER".equals(user.getRole())) {
            if (registration) em.flush();
            notices.send(user.getId(), registration ? AccountSecurityNotices.Event.SIGN_UP : AccountSecurityNotices.Event.SIGN_IN);
        }
        return new AccessTokens.Token(token.accessToken(), token.tokenType(), token.expiresIn(), secret,
                token.reviewerTestMode());
    }

    @Transactional(readOnly = true)
    public AccessTokens.Token refresh(String secret) {
        if (validFormat(secret)) {
            var stored = em.createQuery("""
                    select r from RefreshToken r join fetch r.user u
                    where r.tokenHash = :hash and r.revokedAt is null and r.expiresAt > :now
                      and u.status = 'ACTIVE' and u.emailVerifiedAt is not null
                    """, RefreshToken.class)
                    .setParameter("hash", hash(secret)).setParameter("now", Instant.now())
                    .getResultList().stream().findFirst();
            if (stored.isPresent() && !ledger.contains(stored.get().getUser().getId())) {
                var session = stored.get();
                return access.issue(session.getUser(), session.getId());
            }
        }
        throw new AuthException(HttpStatus.UNAUTHORIZED, "auth.session.expired");
    }

    @Transactional
    public void logout(String secret) {
        if (validFormat(secret)) {
            em.createQuery("""
                    update RefreshToken r set r.revokedAt = :now
                    where r.tokenHash = :hash and r.revokedAt is null
                    """).setParameter("hash", hash(secret)).setParameter("now", Instant.now()).executeUpdate();
        }
    }


    // ADMIN-05.2-C.2: isolated administrator refresh secrets.

    private static boolean validAdminFormat(String secret) {
        return secret != null
                && secret.matches("adm_[A-Za-z0-9_-]{43}");
    }

    private String newAdminSecret() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);

        return "adm_" + Base64.getUrlEncoder()
                .withoutPadding().encodeToString(bytes);
    }

    @Transactional
    public AccessTokens.Token issueAdmin(User user) {

        if (user == null
                || !"ADMIN".equals(user.getRole())
                || !"ACTIVE".equals(user.getStatus())
                || user.getEmailVerifiedAt() == null
                || ledger.contains(user.getId())) {

            throw new AuthException(
                    HttpStatus.UNAUTHORIZED,
                    "auth.session.expired");
        }

        String secret = newAdminSecret();

        var stored = new RefreshToken();

        stored.setUser(user);
        stored.setTokenHash(hash(secret));
        stored.setExpiresAt(
                Instant.now().plusSeconds(ttl));

        em.persist(stored);
        em.flush();

        var token = access.issue(user, stored.getId());

        return new AccessTokens.Token(
                token.accessToken(),
                token.tokenType(),
                token.expiresIn(),
                secret,
                false);
    }

    @Transactional
    public AccessTokens.Token refreshAdmin(String secret) {

        if (!validAdminFormat(secret)) {
            throw new AuthException(
                    HttpStatus.UNAUTHORIZED,
                    "auth.session.expired");
        }

        var stored = em.createQuery("""
                select r from RefreshToken r join fetch r.user u
                where r.tokenHash = :hash
                  and r.revokedAt is null
                  and r.expiresAt > :now
                  and u.status = 'ACTIVE'
                  and u.emailVerifiedAt is not null
                  and u.role = 'ADMIN'
                """, RefreshToken.class)
                .setParameter("hash", hash(secret))
                .setParameter("now", Instant.now())
                .setLockMode(
                    jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
                .getResultList().stream().findFirst();

        if (stored.isEmpty()
                || ledger.contains(stored.get().getUser().getId())) {

            throw new AuthException(
                    HttpStatus.UNAUTHORIZED,
                    "auth.session.expired");
        }

        var session = stored.get();

        return access.issue(
                session.getUser(),
                session.getId());
    }

    @Transactional
    public void logoutAdmin(String secret) {

        if (!validAdminFormat(secret)) {
            return;
        }

        em.createQuery("""
                update RefreshToken r
                set r.revokedAt = :now
                where r.tokenHash = :hash
                  and r.revokedAt is null
                """)
                .setParameter("hash", hash(secret))
                .setParameter("now", Instant.now())
                .executeUpdate();
    }


    private static boolean validFormat(String secret) {
        return secret != null && secret.matches("[A-Za-z0-9_-]{43}");
    }

    private static String hash(String secret) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(secret.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }
}
