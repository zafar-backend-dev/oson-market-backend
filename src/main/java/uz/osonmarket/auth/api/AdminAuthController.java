package uz.osonmarket.auth.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import uz.osonmarket.auth.service.AccessTokens;
import uz.osonmarket.auth.service.CurrentAccount;
import uz.osonmarket.auth.service.PasswordAuthService;
import uz.osonmarket.auth.service.SessionTokens;

@Profile("local-test")
@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {

    private static final String COOKIE = "oson_admin_refresh";

    private static final Set<String> ORIGINS = Set.of(
            "http://localhost:3001",
            "http://127.0.0.1:3001"
    );

    private final PasswordAuthService auth;
    private final SessionTokens sessions;
    private final CurrentAccount accounts;
    private final long ttl;

    public AdminAuthController(
            PasswordAuthService auth,
            SessionTokens sessions,
            CurrentAccount accounts,
            @Value("${jwt.refresh-ttl-seconds}") long ttl) {

        this.auth = auth;
        this.sessions = sessions;
        this.accounts = accounts;
        this.ttl = ttl;
    }

    public record LoginRequest(
            @NotBlank @Size(max = 64) String username,
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(max = 72) String password) {}

    @PostMapping(value = "/sign-in",
            consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> signIn(
            @Valid @RequestBody LoginRequest input,
            HttpServletRequest request,
            Locale locale) {

        checkOrigin(request);

        var result = auth.signInAdmin(
                input.username(),
                input.email(),
                input.password(),
                locale);

        if (!result.requiresCode()
                || result.challengeId() == null) {

            throw new AuthException(
                    HttpStatus.FORBIDDEN,
                    "auth.forbidden");
        }

        return ResponseEntity.accepted()
                .cacheControl(CacheControl.noStore())
                .body(Map.of(
                        "requiresCode", true,
                        "challengeId", result.challengeId()
                ));
    }

    @PostMapping(value = "/sign-in/verify",
            consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> verify(
            @Valid @RequestBody AuthRequests.Verify input,
            HttpServletRequest request) {

        checkOrigin(request);

        var token = auth.verifyAdminSignIn(
                input.challengeId(),
                input.code());

        if (token.refreshSecret() == null
                || !token.refreshSecret().matches(
                        "adm_[A-Za-z0-9_-]{43}")) {

            throw new AuthException(
                    HttpStatus.UNAUTHORIZED,
                    "auth.session.expired");
        }

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE,
                        cookie(token.refreshSecret(),
                                ttl, request).toString())
                .body(publicToken(token));
    }

    @PostMapping(value = "/refresh",
            consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> refresh(
            @CookieValue(name = COOKIE, required = false)
            String secret,
            HttpServletRequest request) {

        checkOrigin(request);

        var token = sessions.refreshAdmin(secret);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(publicToken(token));
    }

    @PostMapping(value = "/logout",
            consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> logout(
            @CookieValue(name = COOKIE, required = false)
            String secret,
            HttpServletRequest request) {

        checkOrigin(request);

        sessions.logoutAdmin(secret);

        return ResponseEntity.noContent()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE,
                        cookie("", 0, request).toString())
                .build();
    }

    @GetMapping("/me")
    public ResponseEntity<CurrentAccount.View> me(
            @AuthenticationPrincipal Jwt token,
            HttpServletRequest request) {

        checkOrigin(request);

        if (token == null) {
            throw new AuthException(
                    HttpStatus.UNAUTHORIZED,
                    "auth.session.expired");
        }

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(accounts.get(
                        UUID.fromString(token.getSubject())));
    }

    private Map<String, Object> publicToken(
            AccessTokens.Token token) {

        return Map.of(
                "accessToken", token.accessToken(),
                "tokenType", token.tokenType(),
                "expiresIn", token.expiresIn()
        );
    }

    private ResponseCookie cookie(
            String value,
            long maxAge,
            HttpServletRequest request) {

        return ResponseCookie.from(COOKIE, value)
                .httpOnly(true)
                .secure(request.isSecure())
                .sameSite("Strict")
                .path("/api/admin/auth")
                .maxAge(Duration.ofSeconds(maxAge))
                .build();
    }

    private void checkOrigin(HttpServletRequest request) {

        String origin = request.getHeader(HttpHeaders.ORIGIN);

        if (origin == null || !ORIGINS.contains(origin)) {
            throw new AuthException(
                    HttpStatus.FORBIDDEN,
                    "auth.forbidden");
        }
    }
}