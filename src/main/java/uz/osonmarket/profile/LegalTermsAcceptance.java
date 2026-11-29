package uz.osonmarket.profile;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import uz.osonmarket.auth.api.AuthException;

@Service
public class LegalTermsAcceptance {
    private final JdbcTemplate db;

    public LegalTermsAcceptance(JdbcTemplate db) {
        this.db = db;
    }

    @Transactional
    public void accept(UUID user, UUID revision) {
        if (!currentRevision().equals(revision)) {
            throw new AuthException(HttpStatus.CONFLICT, "legal.terms.changed");
        }
        db.update("""
                INSERT INTO legal_terms_acceptances(user_id, revision_id) VALUES (?, ?)
                ON CONFLICT (user_id, revision_id) DO NOTHING
                """, user, revision);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void requireAccepted(UUID user) {
        UUID revision = currentRevision();
        boolean accepted = Boolean.TRUE.equals(db.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM legal_terms_acceptances WHERE user_id=? AND revision_id=?)
                """, Boolean.class, user, revision));
        if (!accepted) throw new AuthException(HttpStatus.FORBIDDEN, "legal.terms.required");
    }

    private UUID currentRevision() {
        // Use the publication lock in shared mode so acceptance and posting see a stable revision.
        db.query("SELECT pg_advisory_xact_lock_shared(hashtextextended(?, 0))",
                statement -> statement.setString(1, "legal-document:terms"),
                (org.springframework.jdbc.core.RowCallbackHandler) row -> {});
        var active = db.queryForList("""
                SELECT id FROM legal_document_revisions WHERE document_kind='terms' AND active
                """, UUID.class);
        if (active.isEmpty()) throw new AuthException(HttpStatus.SERVICE_UNAVAILABLE, "legal.terms.unavailable");
        return active.get(0);
    }
}
