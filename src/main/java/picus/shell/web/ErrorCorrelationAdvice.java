package picus.shell.web;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.web.servlet.error.BasicErrorController;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Espone il {@code correlationId} della richiesta alla pagina {@code /error} renderizzata da
 * {@link BasicErrorController}, senza intercettare le eccezioni dei controller di dominio (#159).
 */
@ControllerAdvice(assignableTypes = BasicErrorController.class)
public class ErrorCorrelationAdvice {

    @ModelAttribute("correlationId")
    public String correlationId(HttpServletRequest request) {
        String fromMdc = MDC.get(CorrelationIdFilter.MDC_KEY);
        if (fromMdc != null && !fromMdc.isBlank()) {
            return fromMdc;
        }
        Object fromRequest = request.getAttribute(CorrelationIdFilter.REQUEST_ATTRIBUTE);
        return fromRequest instanceof String id ? id : null;
    }
}