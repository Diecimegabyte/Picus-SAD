package picus.requests.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.requests.application.RequestService;

/** Proposte personali: identità del destinatario risolta nei servizi, mai nel form. */
@Controller
@RequiredArgsConstructor
public class OperatoreController {
    private final RequestService requests;

    @GetMapping("/operatore")
    String dashboard(Model model) {
        model.addAttribute("proposals", requests.listForOperator());
        return "requests/operatore";
    }

    @PostMapping("/operatore/proposals/{requestId}/{proposalId}/accept")
    String accept(@PathVariable UUID requestId, @PathVariable UUID proposalId,
                  @ModelAttribute AppointmentForm appointment, RedirectAttributes redirect) {
        try {
            requests.acceptForOperator(requestId, proposalId, appointment.toAppointment());
            redirect.addFlashAttribute("message", "Proposta accettata. Appuntamento confermato e OPT informata.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/operatore";
    }

    @PostMapping("/operatore/proposals/{requestId}/{proposalId}/refuse")
    String refuse(@PathVariable UUID requestId, @PathVariable UUID proposalId, RedirectAttributes redirect) {
        requests.refuseForOperator(requestId, proposalId);
        redirect.addFlashAttribute("message", "Proposta rifiutata. Il Banco può individuare un altro erogatore.");
        return "redirect:/operatore";
    }
}
