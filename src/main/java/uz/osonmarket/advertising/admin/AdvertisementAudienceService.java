package uz.osonmarket.advertising.admin;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.auth.persistence.AuthLocks;
import uz.osonmarket.auth.persistence.UserRepository;

@Service
class AdvertisementAudienceService {

    private final AdvertisementRepository advertisements;
    private final AdvertisementDisplaySettingsRepository settings;
    private final UserRepository users;
    private final AuthLocks locks;
    private final AdvertisementDispatchRepository dispatches;

    AdvertisementAudienceService(
        AdvertisementRepository advertisements,
        AdvertisementDisplaySettingsRepository settings,
        UserRepository users,
        AuthLocks locks,
        AdvertisementDispatchRepository dispatches
    ) {
        this.advertisements = advertisements;
        this.settings = settings;
        this.users = users;
        this.locks = locks;
        this.dispatches = dispatches;
    }

    @Transactional(readOnly = true)
    public AdvertisementAudienceDto.View get(UUID id) {
        requireAdvertisement(id);

        return settings.findById(id)
            .map(this::view)
            .orElseGet(() -> new AdvertisementAudienceDto.View(
                AdvertisementAudienceDto.Mode.DISABLED,
                null, null, null, null
            ));
    }

    @Transactional
    public AdvertisementAudienceDto.View update(
        UUID id,
        AdvertisementAudienceDto.Input input,
        UUID actorId
    ) {
        locks.lock("advertisement:" + id);

        if (dispatches.existsByAdvertisementId(id)) {
            throw new AuthException(
                HttpStatus.CONFLICT,
                "advertisement.invalidStatus"
            );
        }

        var ad = requireAdvertisement(id);

        if (ad.status == AdvertisementModel.Status.ARCHIVED) {
            throw new AuthException(
                HttpStatus.CONFLICT,
                "advertisement.invalidStatus"
            );
        }

        if (input.mode() == null
            || (input.mode() == AdvertisementAudienceDto.Mode.ALL_USERS
                && !input.confirmPublic())) {
            throw new AuthException(
                HttpStatus.CONFLICT,
                "advertisement.audienceNotReady"
            );
        }

        var existing = settings.findById(id);

        var item = existing.orElseGet(
            AdvertisementDisplaySettings::new
        );

        if (input.mode() == AdvertisementAudienceDto.Mode.ALL_USERS) {

            if (existing.isEmpty()) {
                throw new AuthException(
                    HttpStatus.CONFLICT,
                    "advertisement.displaySettingsRequired"
                );
            }

            if (ad.status != AdvertisementModel.Status.DRAFT
                && ad.status != AdvertisementModel.Status.PAUSED) {
                throw new AuthException(
                    HttpStatus.CONFLICT,
                    "advertisement.invalidStatus"
                );
            }
        }

        UUID targetUserId = null;

        if (input.mode() == AdvertisementAudienceDto.Mode.TEST_ONLY) {

            if (existing.isEmpty()) {
                throw new AuthException(
                    HttpStatus.CONFLICT,
                    "advertisement.displaySettingsRequired"
                );
            }

            if (ad.status != AdvertisementModel.Status.DRAFT
                && ad.status != AdvertisementModel.Status.PAUSED) {
                throw new AuthException(
                    HttpStatus.CONFLICT,
                    "advertisement.invalidStatus"
                );
            }

            targetUserId = resolveAccount(input.email()).id();

            if (targetUserId == null) {
                throw new AuthException(
                    HttpStatus.CONFLICT,
                    "advertisement.invalidStatus"
                );
            }
        }

        item.advertisementId = id;

        item.audienceMode =
            AdvertisementDisplaySettings.AudienceMode.valueOf(
                input.mode().name()
            );

        item.testUserId = targetUserId;
        item.audienceUpdatedAt = Instant.now();
        item.audienceUpdatedBy = actorId;
        item.updatedAt = Instant.now();

        return view(settings.save(item));
    }

    @Transactional(readOnly = true)
    public AccountView resolveAccount(String email) {
        if (email == null || email.isBlank()) {
            throw new AuthException(
                HttpStatus.BAD_REQUEST,
                "advertisement.testEmailRequired"
            );
        }

        var normalized = email.trim()
            .toLowerCase(Locale.ROOT);

        var user = users.findByEmail(normalized)
            .filter(account ->
                "USER".equals(account.getRole())
                && "ACTIVE".equals(account.getStatus())
                && account.getEmailVerifiedAt() != null
                && !account.isReviewerTestAccount()
            )
            .orElseThrow(() -> new AuthException(
                HttpStatus.NOT_FOUND,
                "advertisement.testAccountNotFound"
            ));

        return new AccountView(
            user.getId(),
            user.getEmail()
        );
    }

    private Advertisement requireAdvertisement(UUID id) {
        return advertisements.findById(id)
            .orElseThrow(() -> new AuthException(
                HttpStatus.NOT_FOUND,
                "advertisement.notFound"
            ));
    }

    private AdvertisementAudienceDto.View view(
        AdvertisementDisplaySettings item
    ) {
        String email = item.testUserId == null
            ? null
            : users.findById(item.testUserId)
                .map(user -> user.getEmail())
                .orElse(null);

        return new AdvertisementAudienceDto.View(
            AdvertisementAudienceDto.Mode.valueOf(
                item.audienceMode.name()
            ),
            item.testUserId,
            email,
            item.audienceUpdatedAt,
            item.audienceUpdatedBy
        );
    }

    public record AccountView(UUID id, String email) {}
}