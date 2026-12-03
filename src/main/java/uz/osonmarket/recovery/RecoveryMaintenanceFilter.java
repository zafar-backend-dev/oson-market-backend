package uz.osonmarket.recovery;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RecoveryMaintenanceFilter extends OncePerRequestFilter {
    private final Path marker;
    private final RestoreGate restoreGate;
    private final JdbcTemplate db;
    private final String probeToken;

    public RecoveryMaintenanceFilter(@Value("${app.recovery.maintenance-marker:}") String markerPath,
                                     @Value("${app.recovery.probe-token:}") String probeToken,
                                     RestoreGate restoreGate, JdbcTemplate db) {
        marker = markerPath.isBlank() ? null : Path.of(markerPath);
        this.probeToken = probeToken;
        this.restoreGate = restoreGate;
        this.db = db;
        if (marker != null && !marker.isAbsolute()) {
            throw new IllegalArgumentException("Recovery maintenance marker must be an absolute path");
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if ("/internal/recovery-ready".equals(request.getRequestURI())) {
            probe(request, response);
            return;
        }
        if (marker == null || Files.notExists(marker, LinkOption.NOFOLLOW_LINKS)) {
            chain.doFilter(request, response);
            return;
        }
        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Retry-After", "60");
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("""
                {"code":"RECOVERY_MAINTENANCE","messageUz":"Do‘kon vaqtincha texnik xizmatda. Birozdan keyin qayta urinib ko‘ring.","messageRu":"В магазине временно проводятся технические работы. Попробуйте немного позже."}
                """);
    }

    private void probe(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-store");
        String supplied = request.getHeader("X-Recovery-Probe");
        if (!"GET".equals(request.getMethod()) || !probeToken.matches("[a-f0-9]{64}")
                || supplied == null || !MessageDigest.isEqual(probeToken.getBytes(StandardCharsets.US_ASCII),
                supplied.getBytes(StandardCharsets.UTF_8))) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if (!restoreGate.isReady()) {
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            return;
        }
        String identity = db.queryForObject("""
                SELECT current_database() || ':' ||
                       coalesce(current_setting('osonmarket.restore_generation', true), '')
                FROM (SELECT count(*) FROM public.orders) orders
                CROSS JOIN (SELECT count(*) FROM public.products) products
                CROSS JOIN (SELECT count(*) FROM public.categories) categories
                """, String.class);
        response.setContentType("text/plain");
        response.getWriter().write(identity);
    }
}
