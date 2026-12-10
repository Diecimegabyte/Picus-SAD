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
 * {@code Retry-After}. Sta nella catena di Spring Security dopo {@code HeaderWriterFilter}, così il 429 ha HSTS e gli
 * altri header di sicurezza, e prima di CSRF, autenticazione e controller. I file statici non si contano: una pagina
 * ne carica diversi, e sono gli stessi per tutti.
 *
 * <p>L'IP è quello di {@code request.getRemoteAddr()}. Dietro un proxy fidato, con
 * {@code server.forward-headers-strategy: native}, Tomcat lo ricava da {@code X-Forwarded-For} solo se la richiesta
 * arriva da un indirizzo interno: un header scritto dal client non permette di aggirare il limite.
 *
 * <p>Con HTTPS obbligatorio le richieste HTTP non si contano: Spring Security le rimanda subito a HTTPS, senza
 * eseguire nulla, e il redirect deve arrivare anche a quota esaurita. Il limite vale per le richieste HTTPS, sempre
 * prima dell'autenticazione.
 */
@Slf4j
public class RequestRateLimitFilter extends OncePerRequestFilter {

    private static final List<String> STATIC_PREFIXES = List.of("/css/", "/js/", "/fonts/", "/img/");
    private static final String STATIC_FAVICON = "/favicon.ico";

    static final String TOO_MANY_REQUESTS_MESSAGE =
            "Troppe richieste da questo indirizzo in poco tempo. Attendi qualche secondo e riprova.";

    private final RequestRateLimiter limiter;
    private final boolean requireHttps;

    public RequestRateLimitFilter(RequestRateLimiter limiter, boolean requireHttps) {
        this.limiter = Objects.requireNonNull(limiter, "Limitatore obbligatorio");
        this.requireHttps = requireHttps;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (requireHttps && !request.isSecure()) {
            return true;
        }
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
        // Solo l'evento (QS-03): né IP né percorso, che può contenere dati. L'ID di correlazione è nel MDC
        // (cid nel pattern di logback-spring.xml) e collega la riga alla richiesta.
        log.warn("Limite di richieste superato: risposta 429");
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
