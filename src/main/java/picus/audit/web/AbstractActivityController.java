package picus.audit.web;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.data.domain.Page;
import org.springframework.ui.Model;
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
            String rawTipo, String rawDal, String rawAl, String rawPage, Model model) {
        AtomicBoolean invalidParam = new AtomicBoolean(false);

        AuditEventType validType = parseType(rawTipo, invalidParam);
        LocalDate validDal = parseDate(rawDal, invalidParam);
        LocalDate validAl = parseDate(rawAl, invalidParam);
        int validPage = parsePage(rawPage, invalidParam);

        model.addAttribute("basePath", basePath());
        model.addAttribute("eventTypes", AuditEventType.byScope(scope()));
        model.addAttribute("selectedType", validType);
        model.addAttribute("dal", validDal);
        model.addAttribute("al", validAl);

        if (invalidParam.get()) {
            model.addAttribute("error", "Parametro di filtro non valido: verifica tipo di evento, date e pagina.");
            model.addAttribute("events", Page.empty());
            return viewName();
        }

        try {
            model.addAttribute("events", loadEvents(validType, validDal, validAl, validPage));
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("events", Page.empty());
        }
        return viewName();
    }

    private AuditEventType parseType(String raw, AtomicBoolean invalid) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            AuditEventType parsed = AuditEventType.valueOf(raw.trim());
            if (parsed.getScope() == scope()) {
                return parsed;
            }
        } catch (IllegalArgumentException ignored) {
            // gestito sotto tramite invalid
        }
        invalid.set(true);
        return null;
    }

    private static LocalDate parseDate(String raw, AtomicBoolean invalid) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            invalid.set(true);
            return null;
        }
    }

    private static int parsePage(String raw, AtomicBoolean invalid) {
        if (raw == null || raw.isBlank()) {
            return 0;
        }
        try {
            int parsed = Integer.parseInt(raw.trim());
            if (parsed < 0) {
                invalid.set(true);
                return 0;
            }
            return parsed;
        } catch (NumberFormatException ex) {
            invalid.set(true);
            return 0;
        }
    }
}
