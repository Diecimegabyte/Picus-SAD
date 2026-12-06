package picus.audit.web;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import picus.audit.api.AuditEventType;
import picus.audit.api.AuditEventView;
import picus.audit.api.AuditScope;

/**
 * Logica comune alle pagine di consultazione del registro attività.
 */
abstract class AbstractActivityController {

    protected abstract AuditScope scope();

    protected abstract String basePath();

    protected abstract String viewName();

    protected abstract Page<AuditEventView> loadEvents(
            AuditEventType tipo, LocalDate dal, LocalDate al, int page);

    protected String renderActivity(
            AuditEventType tipo, LocalDate dal, LocalDate al, int page, Model model) {
        populateCommonModel(model, tipo, dal, al);
        try {
            model.addAttribute("events", loadEvents(tipo, dal, al, page));
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("events", Page.empty());
        }
        return viewName();
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    String handleInvalidFilterParameter(
            MethodArgumentTypeMismatchException ex, HttpServletRequest request, Model model) {
        AuditEventType validType = parseValidType(request.getParameter("tipo"));
        LocalDate validDal = parseValidDate(request.getParameter("dal"));
        LocalDate validAl = parseValidDate(request.getParameter("al"));
        populateCommonModel(model, validType, validDal, validAl);
        model.addAttribute("error", "Parametro di filtro non valido: verifica tipo di evento e date.");
        model.addAttribute("events", Page.empty());
        return viewName();
    }

    private void populateCommonModel(Model model, AuditEventType tipo, LocalDate dal, LocalDate al) {
        model.addAttribute("basePath", basePath());
        model.addAttribute("eventTypes", AuditEventType.byScope(scope()));
        model.addAttribute("selectedType", tipo);
        model.addAttribute("dal", dal);
        model.addAttribute("al", al);
    }

    private AuditEventType parseValidType(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            AuditEventType parsed = AuditEventType.valueOf(raw.trim());
            return parsed.getScope() == scope() ? parsed : null;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static LocalDate parseValidDate(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (RuntimeException ex) {
            return null;
        }
    }
}