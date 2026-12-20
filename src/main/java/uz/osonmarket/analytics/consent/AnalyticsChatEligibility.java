package uz.osonmarket.analytics.consent;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.auth.persistence.UserRepository;

@Service
public class AnalyticsChatEligibility {

    private final UserRepository users;

    public AnalyticsChatEligibility(UserRepository users) {
        this.users = users;
    }

    @Transactional(
            propagation = Propagation.REQUIRES_NEW,
            readOnly = true,
            timeout = 5)
    public boolean isEligible(UUID userId) {

        if (userId == null) {
            return false;
        }

        return users.findById(userId)
                .filter(user ->
                        "USER".equals(String.valueOf(user.getRole()))
                        && "ACTIVE".equals(String.valueOf(user.getStatus()))
                        && !user.isReviewerTestAccount())
                .isPresent();
    }
}