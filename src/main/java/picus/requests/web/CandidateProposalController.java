package picus.requests.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.requests.application.RequestService;
import picus.requests.domain.InvalidTransitionException;

/**
 * Proposte ricevute dal candidato che risponde dal proprio account: OPT erogatrice e Operatore pagato dal Banco.
 * Le due aree usano la stessa pagina; il percorso di base viene passato al modello. L'erogatore accetta o rifiuta;
 * l'appuntamento lo fissa poi il Banco (US-42) e l'erogatore lo vede in sola lettura.
 */
@Controller
@RequiredArgsConstructor
public class CandidateProposalController {
    private static final String OPT_BASE = "/opt";
    private static final String OPERATOR_BASE = "/operatore";
    private static final String ALREADY_ANSWERED = "La proposta ha già ricevuto una risposta. Aggiornare la pagina.";
    private final RequestService requests;

    @GetMapping("/opt/proposals")
    String listForOpt(Model model) { return list(model, OPT_BASE); }

    @GetMapping("/operatore/proposals")
    String listForOperator(Model model) {
        model.addAttribute("assigned", requests.listAssignedToCandidate());
        model.addAttribute("assignedBase", OPERATOR_BASE);
        return list(model, OPERATOR_BASE);
    }

    /** L'erogatore accetta senza indicare l'appuntamento (US-42, criterio 1). */
    @PostMapping({"/opt/proposals/{requestId}/{proposalId}/accept", "/operatore/proposals/{requestId}/{proposalId}/accept"})
    String accept(@PathVariable UUID requestId, @PathVariable UUID proposalId, HttpServletRequest http,
                  RedirectAttributes redirect) {
        String base = base(http);
        try {
            requests.acceptAsCandidate(requestId, proposalId);
            redirect.addFlashAttribute("success",
                "Proposta accettata. Il Banco fisserà l'appuntamento: riceverai una notifica con data e ora.");
        } catch (InvalidTransitionException | IllegalArgumentException | ObjectOptimisticLockingFailureException e) {
            redirect.addFlashAttribute("error", ALREADY_ANSWERED);
        }
        return "redirect:" + base + "/proposals";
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

    /** Area dell'utente, ricavata dal percorso chiamato: {@code /opt} oppure {@code /operatore}. */
    private static String base(HttpServletRequest request) {
        return request.getRequestURI().startsWith(request.getContextPath() + OPERATOR_BASE) ? OPERATOR_BASE : OPT_BASE;
    }

    private String list(Model model, String base) {
        model.addAttribute("proposals", requests.listPendingProposalsForCandidate());
        model.addAttribute("base", base);
        return "requests/proposte";
    }
}
