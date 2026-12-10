package picus.identity.infrastructure;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Limite generale di richieste per indirizzo IP (#157): oltre la soglia risponde {@code 429 Too Many Requests} con
 * {@code Retry-After}, prima di Spring Security e dei controller. I file statici non si contano: una pagina ne carica
 * diversi, e sono gli stessi per tutti.
 *
 * <p>L'IP è quello di {@code request.getRemoteAddr()}. Dietro un proxy fidato, con
 * {@code server.forward-headers-strategy: native}, Tomcat lo ricava da {@code X-Forwarded-For} solo se la richiesta
 * arriva da un indirizzo interno: un header scritto dal client non permette di aggirare il limite.
 */
@Slf4j
public class RequestRateLimitFilter extends OncePerRequestFilter {

    private static final List<String> STATIC_PREFIXES = List.of("/css/", "/js/", "/fonts/", "/img/");
    private static final String STATIC_FAVICON = "/favicon.ico";

    static final String TOO_MANY_REQUESTS_MESSAGE =
            "Troppe richieste da questo indirizzo in poco tempo. Attendi qualche secondo e riprova.";

    private final RequestRateLimiter limiter;

    public RequestRateLimitFilter(RequestRateLimiter limiter) {
        this.limiter = Objects.requireNonNull(limiter, "Limitatore obbligatorio");
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return path.equals(STATIC_FAVICON) || STATIC_PREFIXES.stream().anyMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<Duration> retryAfter = limiter.tryAcquire(request.getRemoteAddr());
        if (retryAfter.isEmpty()) {
            chain.doFilter(request, response);
            return;
        }
        // Né l'IP né l'indirizzo completo nel log (QS-03): basta sapere che il limite è scattato e dove.
        log.warn("Limite di richieste superato: {} {}", request.getMethod(), request.getRequestURI());
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(Math.max(1, ceilSeconds(retryAfter.get()))));
        response.setContentType(MediaType.TEXT_PLAIN_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(TOO_MANY_REQUESTS_MESSAGE);
    }

    private static long ceilSeconds(Duration duration) {
        return duration.getSeconds() + (duration.getNano() > 0 ? 1 : 0);
    }
}
