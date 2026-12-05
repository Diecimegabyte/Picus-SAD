package picus.shell.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Associa a ogni richiesta HTTP un identificativo di correlazione univoco nell'MDC e nell'header
 * {@code X-Correlation-Id}, registrando eventuali errori non gestiti prima di propagarli (#159).
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String HEADER_NAME = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";
    public static final String REQUEST_ATTRIBUTE = CorrelationIdFilter.class.getName() + ".CORRELATION_ID";

    private static final Pattern SAFE_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9-]{8,64}$");

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String correlationId = resolveCorrelationId(request.getHeader(HEADER_NAME));
        request.setAttribute(REQUEST_ATTRIBUTE, correlationId);
        response.setHeader(HEADER_NAME, correlationId);
        MDC.put(MDC_KEY, correlationId);
        try {
            filterChain.doFilter(request, response);
        } catch (Exception ex) {
            log.error("Errore applicativo non gestito su {} {} [correlationId={}]",
                    request.getMethod(), request.getRequestURI(), correlationId, ex);
            throw ex;
        } finally {
            MDC.remove(MDC_KEY);
        }
    }

    static String resolveCorrelationId(String incomingHeader) {
        if (incomingHeader != null && SAFE_ID_PATTERN.matcher(incomingHeader).matches()) {
            return incomingHeader;
        }
        return UUID.randomUUID().toString();
    }
}