package uz.osonmarket.auth.api;

import jakarta.servlet.http.HttpServletRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import uz.osonmarket.analytics.session.AnalyticsLogoutCheckpointAdapter;
import uz.osonmarket.analytics.consent.AnalyticsAuthEvents;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import uz.osonmarket.auth.service.AccountSecurityNotices;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import uz.osonmarket.auth.service.AccessTokens;
import uz.osonmarket.auth.service.SessionTokens;

@RestController
@RequestMapping("/api/auth")
public class SessionController {
    static final String COOKIE = "oson_refresh";
    private final SessionTokens sessions;
    private final AnalyticsLogoutCheckpointAdapter analyticsCheckpoint;

    @org.springframework.beans.factory.annotation.Autowired
    private AnalyticsAuthEvents analyticsAuthEvents;

    private final ObjectMapper objectMapper;
    private final JwtDecoder accessTokens;
    private final AccountSecurityNotices notices;
    private final long ttl;
    private final String origin;
    private final String localOrigin;
    private final List<String> mobileOrigins;

    public SessionController(SessionTokens sessions, JwtDecoder accessTokens, AccountSecurityNotices notices,
                             @Value("${jwt.refresh-ttl-seconds}") long ttl,
                             @Value("${app.cors-origin}") String origin,
                             @Value("${app.local-frontend-origin}") String localOrigin,
                             @Value("${app.mobile-frontend-origins}") List<String> mobileOrigins,
                             AnalyticsLogoutCheckpointAdapter analyticsCheckpoint,
                             ObjectMapper objectMapper) {
        this.sessions = sessions;
        this.analyticsCheckpoint = analyticsCheckpoint;
        this.objectMapper = objectMapper;
        this.accessTokens = accessTokens;
        this.notices = notices;
        this.ttl = ttl;
        this.origin = origin;
        this.localOrigin = localOrigin;
        this.mobileOrigins = List.copyOf(mobileOrigins);
    }

    @PostMapping(value = "/refresh", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AccessTokens.Token> refresh(@CookieValue(name = COOKIE, required = false) String secret,
                                                       HttpServletRequest request) {
        checkOrigin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(sessions.refresh(secret));
    }

    @PostMapping(value = "/logout", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> logout(@CookieValue(name = COOKIE, required = false) String secret,
                                       HttpServletRequest request) {
        checkOrigin(request);

        try {

            if (request.getContentLengthLong() >= 0
                    && request.getContentLengthLong() <= 4096) {

                byte[] payload = request.getInputStream()
                        .readNBytes(4097);

                if (payload.length > 0
                        && payload.length <= 4096) {

                    JsonNode body =
                            objectMapper.readTree(payload);

                    analyticsCheckpoint.capture(
                            secret,
                            body
                    );
                }
            }

        } catch (Exception ignored) {
            // Optional analytics must never prevent logout.
        }

        sessions.logout(secret);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, cookie("", 0, request).toString()).build();
    }

    void attach(ResponseEntity.BodyBuilder response, AccessTokens.Token token, HttpServletRequest request) {
        if (token.refreshSecret() != null) {
            rememberDevice(request.getHeader("X-Oson-Installation"), token.accessToken());
            response.header(HttpHeaders.SET_COOKIE, cookie(token.refreshSecret(), ttl, request).toString());
            recordAnalyticsLogin(token);
        }
    }

    private void recordAnalyticsLogin(AccessTokens.Token token) {
        if (analyticsAuthEvents == null || token == null) {
            return;
        }

        try {
            var jwt = accessTokens.decode(token.accessToken());

            UUID userId = UUID.fromString(jwt.getSubject());

            Object sessionClaim = jwt.getClaims().get("sid");

            if (!(sessionClaim instanceof String value)
                    || value.length() != 36) {
                return;
            }

            UUID authSessionId = UUID.fromString(value);

            if (!authSessionId.toString().equalsIgnoreCase(value)) {
                return;
            }

            analyticsAuthEvents.loginSucceeded(
                    userId,
                    authSessionId);

        } catch (RuntimeException ignored) {
            // Optional analytics must never prevent authentication.
        }
    }

    private void rememberDevice(String installation, String token) {
        if (installation == null || installation.length() != 36) return;
        try {
            UUID device = UUID.fromString(installation);
            UUID owner = UUID.fromString(accessTokens.decode(token).getSubject());
            notices.rememberDevice(owner, device);
        } catch (IllegalArgumentException | JwtException ignored) {
            // Invalid optional installation identifiers and revoked sessions are ignored.
        }
    }

    private ResponseCookie cookie(String value, long maxAge, HttpServletRequest request) {
        boolean secure = request.isSecure() || origin.startsWith("https://");
        return ResponseCookie.from(COOKIE, value).httpOnly(true)
                .secure(secure).sameSite(secure ? "None" : "Lax")
                .path("/api/auth").maxAge(Duration.ofSeconds(maxAge)).build();
    }

    private void checkOrigin(HttpServletRequest request) {
        String supplied = request.getHeader(HttpHeaders.ORIGIN);
        if (supplied != null && !origin.equals(supplied) && !localOrigin.equals(supplied) && !mobileOrigins.contains(supplied)
                && !supplied.equals(request.getScheme() + "://" + request.getHeader(HttpHeaders.HOST))) {
            throw new AuthException(HttpStatus.FORBIDDEN, "auth.forbidden");
        }
    }
}
