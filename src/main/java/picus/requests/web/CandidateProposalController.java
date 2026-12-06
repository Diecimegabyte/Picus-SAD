package picus.requests.web;

import jakarta.servlet.http.HttpServletRequest;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.requests.application.AppointmentTarget;
import picus.requests.application.RequestService;
import picus.requests.domain.AppointmentDetails;
import picus.requests.domain.InvalidAppointmentException;
import picus.requests.domain.InvalidTransitionException;

/**
 * Proposte ricevute dal candidato che risponde dal proprio account: OPT erogatrice e Operatore pagato dal Banco.
 * Le due aree usano la stessa pagina; il percorso di base viene passato al modello. Accettare apre la pagina
 * dell'appuntamento (US-36): accettazione e appuntamento si salvano insieme.
 */
@Controller
@RequiredArgsConstructor
public class CandidateProposalController {
    private static final String OPT_BASE = "/opt";
    private static final String OPERATOR_BASE = "/operatore";
    private final RequestService requests;

    @GetMapping("/opt/proposals")
    String listForOpt(Model model) { return list(model, OPT_BASE); }

    @GetMapping("/operatore/proposals")
    String listForOperator(Model model) {
        model.addAttribute("assigned", requests.listAssignedToCandidate());
        model.addAttribute("assignedBase", OPERATOR_BASE);
        return list(model, OPERATOR_BASE);
    }

    @GetMapping({"/opt/proposals/{requestId}/{proposalId}/accept", "/operatore/proposals/{requestId}/{proposalId}/accept"})
    String acceptPage(@PathVariable UUID requestId, @PathVariable UUID proposalId, Model model, RedirectAttributes redirect,
                      HttpServletRequest http) {
        String base = base(http);
        try {
            return AppointmentPage.accept(model, requests.findProposalToAccept(requestId, proposalId),
                AppointmentForm.empty(), acceptPath(base, requestId, proposalId), base + "/proposals");
        } catch (InvalidTransitionException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:" + base + "/proposals";
        }
    }

    @PostMapping({"/opt/proposals/{requestId}/{proposalId}/accept", "/operatore/proposals/{requestId}/{proposalId}/accept"})
    String accept(@PathVariable UUID requestId, @PathVariable UUID proposalId, HttpServletRequest http,
                  @ModelAttribute("form") AppointmentForm form, BindingResult errors, Model model,
                  RedirectAttributes redirect) {
        String base = base(http);
        try {
            AppointmentDetails details = form.toDetails(errors);
            if (details != null) {
                requests.acceptAsCandidate(requestId, proposalId, details);
                redirect.addFlashAttribute("success", "Proposta accettata e appuntamento fissato.");
                return "redirect:" + base + "/proposals";
            }
        } catch (InvalidAppointmentException e) {
            AppointmentForm.reject(e, errors);
        } catch (InvalidTransitionException | ObjectOptimisticLockingFailureException e) {
            redirect.addFlashAttribute("error", "La proposta ha già ricevuto una risposta. Aggiornare la pagina.");
            return "redirect:" + base + "/proposals";
        }
        return AppointmentPage.accept(model, requests.findProposalToAccept(requestId, proposalId), form,
            acceptPath(base, requestId, proposalId), base + "/proposals");
    }

    @PostMapping({"/opt/proposals/{requestId}/{proposalId}/refuse", "/operatore/proposals/{requestId}/{proposalId}/refuse"})
    String refuse(@PathVariable UUID requestId, @PathVariable UUID proposalId, HttpServletRequest http,
                  RedirectAttributes redirect) {
        String base = base(http);
        try {
            requests.refuseAsCandidate(requestId, proposalId);
            redirect.addFlashAttribute("success", "Proposta rifiutata.");
        } catch (InvalidTransitionException | IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:" + base + "/proposals";
    }

    /** Richiesta accettata senza appuntamento: l'erogatore lo fissa ora (US-36, criterio 6). */
    @GetMapping({"/opt/assigned/{requestId}/appointment", "/operatore/assigned/{requestId}/appointment"})
    String schedulePage(@PathVariable UUID requestId, HttpServletRequest http, Model model,
                        RedirectAttributes redirect) {
        String base = base(http);
        try {
            return AppointmentPage.schedule(model, requests.findAcceptedWithoutAppointment(requestId),
                AppointmentForm.empty(), base + "/assigned/" + requestId + "/appointment", assignedPage(base));
        } catch (InvalidTransitionException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:" + assignedPage(base);
        }
    }

    @PostMapping({"/opt/assigned/{requestId}/appointment", "/operatore/assigned/{requestId}/appointment"})
    String schedule(@PathVariable UUID requestId, HttpServletRequest http,
                    @ModelAttribute("form") AppointmentForm form, BindingResult errors, Model model,
                    RedirectAttributes redirect) {
        String base = base(http);
        try {
            AppointmentDetails details = form.toDetails(errors);
            if (details != null) {
                requests.scheduleAppointmentAsCandidate(requestId, details);
                redirect.addFlashAttribute("success", "Appuntamento fissato.");
                return "redirect:" + assignedPage(base);
            }
        } catch (InvalidAppointmentException e) {
            AppointmentForm.reject(e, errors);
        } catch (InvalidTransitionException | ObjectOptimisticLockingFailureException e) {
            redirect.addFlashAttribute("error", "L'appuntamento di questa richiesta è già fissato. Aggiornare la pagina.");
            return "redirect:" + assignedPage(base);
        }
        AppointmentTarget target = requests.findAcceptedWithoutAppointment(requestId);
        return AppointmentPage.schedule(model, target, form, base + "/assigned/" + requestId + "/appointment",
            assignedPage(base));
    }

    /** Area dell'utente, ricavata dal percorso chiamato: {@code /opt} oppure {@code /operatore}. */
    private static String base(HttpServletRequest request) {
        return request.getRequestURI().startsWith(request.getContextPath() + OPERATOR_BASE) ? OPERATOR_BASE : OPT_BASE;
    }

    private String list(Model model, String base) {
        model.addAttribute("proposals", requests.listPendingProposalsForCandidate());
        model.addAttribute("base", base);
        return "requests/proposte";
    }

    /** Le richieste assegnate si leggono nelle proposte (operatore) o nell'elenco delle richieste (OPT). */
    private static String assignedPage(String base) {
        return OPERATOR_BASE.equals(base) ? OPERATOR_BASE + "/proposals" : OPT_BASE + "/requests";
    }

    private static String acceptPath(String base, UUID requestId, UUID proposalId) {
        return base + "/proposals/" + requestId + "/" + proposalId + "/accept";
    }
}
