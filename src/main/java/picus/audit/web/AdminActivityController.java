package picus.audit.web;

import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import picus.audit.api.AuditEventType;
import picus.audit.api.AuditEventView;
import picus.audit.api.AuditScope;
import picus.audit.application.AuditQueryService;

/**
 * Pagina "Registro attività" dell'area Amministratore Account (sola lettura, account e OPT).
 */
@Controller
@RequiredArgsConstructor
class AdminActivityController {

    private final AuditQueryService auditQueries;

    @GetMapping("/admin/activity")
    String index(
            @RequestParam(required = false) AuditEventType tipo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate al,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        model.addAttribute("eventTypes", AuditEventType.byScope(AuditScope.AMMINISTRATORE));
        model.addAttribute("selectedType", tipo);
        model.addAttribute("dal", dal);
        model.addAttribute("al", al);
        try {
            Page<AuditEventView> events = auditQueries.findAdminEvents(tipo, dal, al, page);
            model.addAttribute("events", events);
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("events", Page.empty());
        }
        return "admin/activity";
    }
}