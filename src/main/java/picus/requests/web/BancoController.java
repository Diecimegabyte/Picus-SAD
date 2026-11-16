package picus.requests.web;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.requests.application.RequestNotFoundException;
import picus.requests.application.RequestService;

/** Operazioni riservate al Banco; le letture globali esistono solo nei casi d'uso Banco. */
@Controller
@RequiredArgsConstructor
@RequestMapping("/banco")
public class BancoController {
    private final RequestService requests;
    private final CatalogQueryService catalog;

    @GetMapping
    String dashboard() { return "requests/banco"; }

    @GetMapping("/requests")
    String list(Model model) {
        model.addAttribute("requests", requests.listForBanco());
        model.addAttribute("banco", true);
        return "requests/list";
    }

    @GetMapping("/requests/{id}")
    String detail(@PathVariable UUID id, Model model) {
        var details = requests.findForBanco(id).orElseThrow(RequestNotFoundException::new);
        model.addAttribute("request", details.request());
        model.addAttribute("measureName", catalog.findById(details.request().measureId()).map(MeasureView::name)
            .orElse("Misura non presente nel catalogo"));
        model.addAttribute("proposals", details.proposals());
        model.addAttribute("pendingProposal", details.pendingProposal());
        model.addAttribute("banco", true);
        model.addAttribute("providers", details.candidates());
        model.addAttribute("nextInQueue", requests.nextInQueueForBanco().orElse(null));
        return "requests/detail";
    }

    @PostMapping("/requests/{id}/take-charge")
    String takeCharge(@PathVariable UUID id) {
        requests.takeCharge(id);
        return redirect(id);
    }

    @PostMapping("/requests/{id}/propose")
    String propose(@PathVariable UUID id, @RequestParam UUID providerId) {
        requests.proposeToProvider(id, providerId);
        return redirect(id);
    }

    @PostMapping("/requests/{id}/provider-refusal")
    String refusal(@PathVariable UUID id, @RequestParam UUID proposalId) {
        requests.recordProviderRefusal(id, proposalId);
        return redirect(id);
    }

    @PostMapping("/requests/{id}/accept")
    String accept(@PathVariable UUID id, @RequestParam UUID proposalId) {
        requests.recordAcceptance(id, proposalId);
        return redirect(id);
    }

    @PostMapping("/requests/{id}/reject")
    String reject(@PathVariable UUID id, @RequestParam String reason) {
        requests.rejectRequest(id, reason);
        return redirect(id);
    }

    private String redirect(UUID id) { return "redirect:/banco/requests/" + id; }
}
