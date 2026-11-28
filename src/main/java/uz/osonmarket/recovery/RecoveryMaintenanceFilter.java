package uz.osonmarket.recovery;

import java.io.IOException;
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
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RecoveryMaintenanceFilter extends OncePerRequestFilter {
    private final Path marker;

    public RecoveryMaintenanceFilter(@Value("${app.recovery.maintenance-marker:}") String markerPath) {
        marker = markerPath.isBlank() ? null : Path.of(markerPath);
        if (marker != null && !marker.isAbsolute()) {
            throw new IllegalArgumentException("Recovery maintenance marker must be an absolute path");
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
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
}
