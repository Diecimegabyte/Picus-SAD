package picus.requests.web;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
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
 * Le due aree usano la stessa pagina; il percorso di base viene passato al modello.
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
        return list(model, OPERATOR_BASE);
    }

    @PostMapping("/opt/proposals/{requestId}/{proposalId}/accept")
    String acceptForOpt(@PathVariable UUID requestId, @PathVariable UUID proposalId, RedirectAttributes redirect) {
        return answer(OPT_BASE, requestId, proposalId, true, redirect);
    }

    @PostMapping("/opt/proposals/{requestId}/{proposalId}/refuse")
    String refuseForOpt(@PathVariable UUID requestId, @PathVariable UUID proposalId, RedirectAttributes redirect) {
        return answer(OPT_BASE, requestId, proposalId, false, redirect);
    }

    @PostMapping("/operatore/proposals/{requestId}/{proposalId}/accept")
    String acceptForOperator(@PathVariable UUID requestId, @PathVariable UUID proposalId, RedirectAttributes redirect) {
        return answer(OPERATOR_BASE, requestId, proposalId, true, redirect);
    }

    @PostMapping("/operatore/proposals/{requestId}/{proposalId}/refuse")
    String refuseForOperator(@PathVariable UUID requestId, @PathVariable UUID proposalId, RedirectAttributes redirect) {
        return answer(OPERATOR_BASE, requestId, proposalId, false, redirect);
    }

    private String list(Model model, String base) {
        model.addAttribute("proposals", requests.listPendingProposalsForCandidate());
        model.addAttribute("base", base);
        return "requests/proposte";
    }

    private String answer(String base, UUID requestId, UUID proposalId, boolean accept, RedirectAttributes redirect) {
        try {
            requests.answerAsCandidate(requestId, proposalId, accept);
            redirect.addFlashAttribute("success", accept ? "Proposta accettata." : "Proposta rifiutata.");
        } catch (InvalidTransitionException | IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:" + base + "/proposals";
    }
}
