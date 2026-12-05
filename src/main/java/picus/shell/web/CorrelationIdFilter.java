package picus.shell.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Genera sul server un identificativo di correlazione univoco per ogni richiesta HTTP, lo inserisce
 * nell'MDC ({@code correlationId}) e nell'header {@code X-Correlation-Id} di risposta (#159).
 *
 * <p>Eventuali valori validi inviati dal client in {@code X-Correlation-Id} vengono registrati in
 * un campo MDC separato ({@code clientCorrelationId}) senza mai sostituire l'ID generato dal server.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String HEADER_NAME = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";
    public static final String CLIENT_MDC_KEY = "clientCorrelationId";
    public static final String REQUEST_ATTRIBUTE = CorrelationIdFilter.class.getName() + ".CORRELATION_ID";

    private static final Pattern SAFE_CLIENT_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9-]{8,64}$");

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String correlationId = UUID.randomUUID().toString();
        request.setAttribute(REQUEST_ATTRIBUTE, correlationId);
        response.setHeader(HEADER_NAME, correlationId);
        MDC.put(MDC_KEY, correlationId);
        sanitizeClientCorrelationId(request.getHeader(HEADER_NAME))
                .ifPresent(clientId -> MDC.put(CLIENT_MDC_KEY, clientId));
        try {
            filterChain.doFilter(request, response);
        } catch (Exception ex) {
            log.error("Errore applicativo non gestito su {} {} [correlationId={}]",
                    request.getMethod(), request.getRequestURI(), correlationId, ex);
            throw ex;
        } finally {
            MDC.remove(MDC_KEY);
            MDC.remove(CLIENT_MDC_KEY);
        }
    }

    static Optional<String> sanitizeClientCorrelationId(String incomingHeader) {
        if (incomingHeader != null && SAFE_CLIENT_ID_PATTERN.matcher(incomingHeader).matches()) {
            return Optional.of(incomingHeader);
        }
        return Optional.empty();
    }
}