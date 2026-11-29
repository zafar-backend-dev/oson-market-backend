package uz.osonmarket.catalog.social;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile/personal-blocks")
public class PersonalUserBlockController {
    private final ProductSocialService social;

    public PersonalUserBlockController(ProductSocialService social) {
        this.social = social;
    }

    @GetMapping
    public List<ProductSocialService.BlockedUser> list(@AuthenticationPrincipal Jwt jwt) {
        return social.blockedUsers(UUID.fromString(jwt.getSubject()));
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unblock(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID userId) {
        social.unblockUser(UUID.fromString(jwt.getSubject()), userId);
    }
}
