package picus.requests.web;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import picus.requests.application.RequestService;

/** Pagina iniziale dell'area riservata: proposte in attesa e richieste assegnate, senza dati di altre aree. */
@Controller
@RequiredArgsConstructor
public class OperatoreController {
    private final RequestService requests;

    @GetMapping("/operatore")
    String dashboard(Model model) {
        model.addAttribute("pendingProposals", requests.listPendingProposalsForCandidate());
        model.addAttribute("assigned", requests.listAssignedToCandidate());
        return "requests/operatore";
    }
}
