package uz.osonmarket.auth.config;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import uz.osonmarket.auth.persistence.AccountProfiles;
import uz.osonmarket.auth.persistence.AuthLocks;
import uz.osonmarket.auth.persistence.UserRepository;
import uz.osonmarket.domain.identity.User;

@Component
@ConditionalOnProperty(name = "app.reviewer-test-provision.enabled", havingValue = "true")
public class ReviewerTestAccountProvisioner implements ApplicationRunner {
    private final UserRepository users;
    private final AccountProfiles profiles;
    private final AuthLocks locks;
    private final PasswordEncoder passwords;
    private final String primaryEmail;
    private final String primaryPassword;
    private final String deletionEmail;
    private final String deletionPassword;

    public ReviewerTestAccountProvisioner(UserRepository users, AccountProfiles profiles, AuthLocks locks,
            PasswordEncoder passwords,
            @Value("${app.reviewer-test-provision.primary-email:}") String primaryEmail,
            @Value("${app.reviewer-test-provision.primary-password:}") String primaryPassword,
            @Value("${app.reviewer-test-provision.deletion-email:}") String deletionEmail,
            @Value("${app.reviewer-test-provision.deletion-password:}") String deletionPassword) {
        this.users = users;
        this.profiles = profiles;
        this.locks = locks;
        this.passwords = passwords;
        this.primaryEmail = primaryEmail;
        this.primaryPassword = primaryPassword;
        this.deletionEmail = deletionEmail;
        this.deletionPassword = deletionPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!args.containsOption("reviewer-test-provision")) return;
        validate(primaryEmail, primaryPassword);
        validate(deletionEmail, deletionPassword);
        String main = normalize(primaryEmail);
        String deletion = normalize(deletionEmail);
        if (main.equals(deletion)) throw new IllegalStateException("Reviewer account configuration is invalid");
        provision(main, "google_reviewer", primaryPassword, "Google", "Reviewer");
        provision(deletion, "google_reviewer_delete", deletionPassword, "Google", "Reviewer Delete");
    }

    private void provision(String email, String username, String password, String firstName, String lastName) {
        locks.lock("account:" + email);
        locks.lock("username:" + username);
        User existingByEmail = users.findByEmail(email).orElse(null);
        User existingByUsername = users.findByUsername(username).orElse(null);
        if (existingByEmail != null && existingByEmail != existingByUsername
                || existingByUsername != null && existingByUsername != existingByEmail) {
            throw new IllegalStateException("Reviewer account identity conflict; no identity values were logged");
        }

        if (existingByEmail == null) {
            User user = profiles.create(email, username, passwords.encode(password), null,
                    firstName, lastName, "uz", "USER");
            user.setReviewerTestAccount(true);
            return;
        }
        if (!existingByEmail.isReviewerTestAccount() || !"USER".equals(existingByEmail.getRole())) {
            throw new IllegalStateException("Reviewer account identity conflict; no identity values were logged");
        }
        existingByEmail.setPasswordHash(passwords.encode(password));
        existingByEmail.setEmailVerifiedAt(Instant.now());
        existingByEmail.setStatus("ACTIVE");
        existingByEmail.setUpdatedAt(Instant.now());
        profiles.ensureProfile(existingByEmail, firstName, lastName);
    }

    private static void validate(String email, String password) {
        if (email == null || !email.strip().matches("(?i)^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || password == null || password.length() < 16
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Reviewer account credentials are missing or do not meet policy");
        }
    }

    private static String normalize(String value) {
        return value.strip().toLowerCase(Locale.ROOT);
    }
}
