package picus.audit.web;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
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
        boolean invalidParam = false;

        AuditEventType validType = null;
        if (rawTipo != null && !rawTipo.isBlank()) {
            try {
                AuditEventType parsed = AuditEventType.valueOf(rawTipo.trim());
                if (parsed.getScope() == scope()) {
                    validType = parsed;
                } else {
                    invalidParam = true;
                }
            } catch (IllegalArgumentException ex) {
                invalidParam = true;
            }
        }

        LocalDate validDal = null;
        if (rawDal != null && !rawDal.isBlank()) {
            try {
                validDal = LocalDate.parse(rawDal.trim());
            } catch (DateTimeParseException ex) {
                invalidParam = true;
            }
        }

        LocalDate validAl = null;
        if (rawAl != null && !rawAl.isBlank()) {
            try {
                validAl = LocalDate.parse(rawAl.trim());
            } catch (DateTimeParseException ex) {
                invalidParam = true;
            }
        }

        int validPage = 0;
        if (rawPage != null && !rawPage.isBlank()) {
            try {
                validPage = Integer.parseInt(rawPage.trim());
                if (validPage < 0) {
                    invalidParam = true;
                    validPage = 0;
                }
            } catch (NumberFormatException ex) {
                invalidParam = true;
            }
        }

        model.addAttribute("basePath", basePath());
        model.addAttribute("eventTypes", AuditEventType.byScope(scope()));
        model.addAttribute("selectedType", validType);
        model.addAttribute("dal", validDal);
        model.addAttribute("al", validAl);

        if (invalidParam) {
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
}
