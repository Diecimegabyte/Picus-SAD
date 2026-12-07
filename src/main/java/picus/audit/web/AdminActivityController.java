package picus.audit.web;

import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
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
class AdminActivityController extends AbstractActivityController {

    private final AuditQueryService auditQueries;

    @GetMapping("/admin/activity")
    String index(
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) String dal,
            @RequestParam(required = false) String al,
            @RequestParam(defaultValue = "0") String page,
            Model model) {
        return renderActivity(tipo, dal, al, page, model);
    }

    @Override
    protected AuditScope scope() {
        return AuditScope.AMMINISTRATORE;
    }

    @Override
    protected String basePath() {
        return "/admin/activity";
    }

    @Override
    protected String viewName() {
        return "admin/activity";
    }

    @Override
    protected Page<AuditEventView> loadEvents(AuditEventType tipo, LocalDate dal, LocalDate al, int page) {
        return auditQueries.findAdminEvents(tipo, dal, al, page);
    }
}
