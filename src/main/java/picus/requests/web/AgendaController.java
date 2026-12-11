package picus.requests.web;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;
import picus.requests.application.AgendaService;
import picus.requests.application.AgendaSide;
import picus.requests.application.AppointmentService;
import picus.requests.domain.AppointmentOutcome;
import picus.requests.domain.AppointmentOutcomeDetails;
import picus.requests.domain.InvalidAppointmentException;
import picus.requests.domain.InvalidTransitionException;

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

    /** Dettaglio della richiesta accettata per chi la eroga: dati della pratica, appuntamento e registrazione esito. */
    @GetMapping({"/opt/assigned/{requestId}", "/operatore/assigned/{requestId}"})
    String assigned(@PathVariable UUID requestId, HttpServletRequest http, Model model) {
        String base = base(http);
        var view = appointments.findAssigned(requestId);
        model.addAttribute("request", view);
        model.addAttribute("base", base);
        AppointmentOutcomeForm.prepareModel(model,
            AppointmentOutcomeForm.empty(view.appointment() != null ? view.appointment().id() : null),
            base + "/assigned/" + requestId + "/outcome");
        return "requests/assegnata";
    }

    /** L'erogatore registra se l'appuntamento si è svolto oppure no, solo dopo il suo orario (US-41). */
    @PostMapping({"/opt/assigned/{requestId}/outcome", "/operatore/assigned/{requestId}/outcome"})
    String recordOutcome(@PathVariable UUID requestId, @ModelAttribute("outcomeForm") AppointmentOutcomeForm form,
                         BindingResult errors, HttpServletRequest http, Model model, RedirectAttributes redirect) {
        String base = base(http);
        try {
            AppointmentOutcomeDetails details = form.toDetails(errors);
            if (details != null) {
                appointments.recordOutcomeAsCandidate(requestId, form.appointmentId(), details);
                redirect.addFlashAttribute("success", details.outcome() == AppointmentOutcome.SVOLTO
                    ? "Esito registrato: appuntamento svolto. L'OPT richiedente riceve una notifica."
                    : "Esito registrato: appuntamento non svolto. La richiesta torna da fissare per il Banco.");
                return "redirect:" + base + "/assigned/" + requestId;
            }
        } catch (InvalidAppointmentException e) {
            errors.rejectValue(e.getField(), "outcome.invalid", e.getMessage());
        } catch (InvalidTransitionException | IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:" + base + "/assigned/" + requestId;
        } catch (ObjectOptimisticLockingFailureException e) {
            redirect.addFlashAttribute("error",
                "L'esito di questo appuntamento è già stato registrato. Aggiornare la pagina.");
            return "redirect:" + base + "/assigned/" + requestId;
        }
        model.addAttribute("request", appointments.findAssigned(requestId));
        model.addAttribute("base", base);
        AppointmentOutcomeForm.prepareModel(model, form, base + "/assigned/" + requestId + "/outcome");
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