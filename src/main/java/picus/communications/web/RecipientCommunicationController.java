package picus.communications.web;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.communications.application.CommunicationInboxService;

/**
 * Area comunicazioni degli Operatori OPT e degli operatori pagati dal Banco (US-12b, US-14, ADR-010 §7).
 *
 * <p>Percorsi riservati a questi due ruoli sia in {@code SecurityConfiguration} sia qui. L'elenco e il
 * dettaglio sono di sola lettura; apertura e conferma di lettura sono POST con CSRF che seguono il pattern
 * Post-Redirect-Get.
 * Una comunicazione assente o di altri risponde sempre 404, senza dire quale dei due casi sia.
 */
@Controller
@RequestMapping("/communications")
@PreAuthorize("hasAnyRole('OPERATORE_OPT', 'OPERATORE_PAGATO_DAL_BANCO')")
@RequiredArgsConstructor
public class RecipientCommunicationController {

    private final CommunicationInboxService inbox;

    /**
     * Le comunicazioni ricevute, dalla più recente, con le non lette in evidenza.
     *
     * @param model modello della vista
     * @return la vista dell'elenco
     */
    @GetMapping
    public String list(Model model) {
        model.addAttribute("communications", inbox.inbox());
        model.addAttribute("unread", inbox.countUnreadForCurrentUser());
        return "communications/inbox-list";
    }

    /**
     * Registra la prima apertura e porta al dettaglio. Usato dal pulsante di ogni comunicazione nell'elenco.
     *
     * @param id comunicazione
     * @return il rinvio al dettaglio
     */
    @PostMapping("/{id}/open")
    public String open(@PathVariable UUID id) {
        if (!inbox.open(id)) {
            throw notFound();
        }
        return "redirect:/communications/" + id;
    }

    /**
     * Conferma la lettura (US-14): registra data, ora e account della prima conferma e torna al dettaglio.
     * Una seconda conferma non cambia la prima.
     *
     * @param id comunicazione
     * @param redirectAttributes messaggio di esito per il dettaglio
     * @return il rinvio al dettaglio
     */
    @PostMapping("/{id}/confirm")
    public String confirm(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        inbox.confirm(id).orElseThrow(RecipientCommunicationController::notFound);
        redirectAttributes.addFlashAttribute("success", "Lettura confermata. Il Banco vede la tua conferma.");
        return "redirect:/communications/" + id;
    }

    /**
     * Dettaglio di sola lettura: oggetto, testo, mittente, data e allegati.
     *
     * @param id comunicazione
     * @param model modello della vista
     * @return la vista del dettaglio
     */
    @GetMapping("/{id}")
    public String detail(@PathVariable UUID id, Model model) {
        model.addAttribute("communication", inbox.detail(id).orElseThrow(RecipientCommunicationController::notFound));
        return "communications/inbox-detail";
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Comunicazione non trovata.");
    }
}
