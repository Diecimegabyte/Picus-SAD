package picus.requests.web;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;
import picus.requests.application.AgendaService;
import picus.requests.application.AgendaSide;
import picus.requests.application.AppointmentService;

/**
 * Agenda degli appuntamenti (US-39) e dettaglio della richiesta assegnata a cui porta, per OPT e Operatori pagati
 * dal Banco. Le due aree usano le stesse pagine; il percorso di base viene dal percorso chiamato.
 */
@Controller
@RequiredArgsConstructor
public class AgendaController {
    private static final String OPERATOR_BASE = "/operatore";
    private static final ZoneId ROME = ZoneId.of("Europe/Rome");
    private final AgendaService agenda;
    private final AppointmentService appointments;

    /**
     * @param periodo {@code passati} per la vista degli appuntamenti passati; altrimenti i prossimi
     * @param vista {@code erogati} o {@code richiesti} per il filtro dell'OPT; altrimenti tutti
     */
    @GetMapping({"/opt/appointments", "/operatore/appointments"})
    String agenda(@RequestParam(required = false) String periodo, @RequestParam(required = false) String vista,
                  HttpServletRequest http, Model model) {
        String base = base(http);
        boolean past = "passati".equals(periodo);
        AgendaSide side = side(vista);
        var view = agenda.agenda(side, Instant.now());
        model.addAttribute("agenda", view);
        model.addAttribute("days", past ? view.past() : view.upcoming());
        model.addAttribute("past", past);
        String shown = view.bothSides() && side != null ? vista : null;
        String period = past ? "passati" : null;
        model.addAttribute("vista", shown);
        model.addAttribute("links", Map.of(
            "upcoming", link(base, null, shown), "past", link(base, "passati", shown),
            "all", link(base, period, null), "provided", link(base, period, "erogati"),
            "requested", link(base, period, "richiesti")));
        model.addAttribute("base", base);
        model.addAttribute("today", LocalDate.now(ROME));
        return "requests/agenda";
    }

    /** Dettaglio della richiesta accettata per chi la eroga: dati della pratica e appuntamento completo. */
    @GetMapping({"/opt/assigned/{requestId}", "/operatore/assigned/{requestId}"})
    String assigned(@PathVariable UUID requestId, HttpServletRequest http, Model model) {
        model.addAttribute("request", appointments.findAssigned(requestId));
        model.addAttribute("base", base(http));
        return "requests/assegnata";
    }

    /** Indirizzo dell'agenda con i soli parametri scelti: niente {@code ?vista=} vuoti. */
    private static String link(String base, String periodo, String vista) {
        return UriComponentsBuilder.fromPath(base + "/appointments")
            .queryParamIfPresent("periodo", Optional.ofNullable(periodo))
            .queryParamIfPresent("vista", Optional.ofNullable(vista))
            .build().toUriString();
    }

    private static AgendaSide side(String vista) {
        if ("erogati".equals(vista)) {
            return AgendaSide.EROGO;
        }
        return "richiesti".equals(vista) ? AgendaSide.RICHIESTO : null;
    }

    private static String base(HttpServletRequest request) {
        return request.getRequestURI().startsWith(request.getContextPath() + OPERATOR_BASE) ? OPERATOR_BASE : "/opt";
    }
}
