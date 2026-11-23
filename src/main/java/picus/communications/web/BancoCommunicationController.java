package picus.communications.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.communications.api.RecipientGroupQueryService;
import picus.communications.application.CommunicationService;
import picus.communications.application.CreateCommunicationCommand;
import picus.communications.domain.AudienceType;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.RecipientGroupNotFoundException;
import picus.identity.api.IdentityQueryService;

/**
 * Invio e storico delle comunicazioni del Banco (US-12a, US-24 AC 3).
 *
 * <p>Il Banco sceglie a chi mandarla (tutte le OPT, tutti gli operatori o un gruppo) e può escludere
 * singoli destinatari da questo invio. I destinatari li risolve {@code RecipientResolver} (ADR-010 §2).
 * Pagina sotto {@code /banco/**}, scritture POST con CSRF e pattern Post-Redirect-Get.
 */
@Controller
@RequestMapping("/banco/communications")
@PreAuthorize("hasRole('OPERATORE_BANCO')")
@RequiredArgsConstructor
public class BancoCommunicationController {

    private static final String VIEW = "communications/banco-list";

    private final CommunicationService communicationService;
    private final RecipientGroupQueryService recipientGroupQueryService;
    private final IdentityQueryService identityQueryService;

    /**
     * Mostra il form di invio e lo storico delle comunicazioni.
     *
     * @param model modello della vista
     * @return la vista
     */
    @GetMapping
    public String listAndNewForm(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", CreateCommunicationForm.empty());
        }
        return render(model);
    }

    /**
     * Invia la comunicazione. Con errori ripresenta il form con i dati inseriti.
     *
     * @param form dati del form
     * @param bindingResult esito della validazione
     * @param model modello della vista
     * @param redirectAttributes messaggio di esito
     * @return il rinvio alla pagina, oppure il form con gli errori
     */
    @PostMapping
    public String createCommunication(
            @Valid @ModelAttribute("form") CreateCommunicationForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        form.validate(bindingResult);
        if (bindingResult.hasErrors()) {
            return render(model);
        }
        try {
            communicationService.createCommunication(new CreateCommunicationCommand(
                    form.title(),
                    form.content(),
                    form.audience(),
                    form.audience() == AudienceType.GRUPPO ? form.groupId() : null,
                    form.excludedIds(),
                    form.category(),
                    identityQueryService.currentUser().userId()));
        } catch (RecipientGroupNotFoundException ex) {
            bindingResult.rejectValue("groupId", "NotFound", "Il gruppo scelto non esiste più");
            return render(model);
        } catch (IllegalArgumentException ex) {
            bindingResult.reject("Invalid", ex.getMessage());
            return render(model);
        }
        redirectAttributes.addFlashAttribute("success", "Comunicazione «" + form.title().trim() + "» inviata.");
        return "redirect:/banco/communications";
    }

    private String render(Model model) {
        model.addAttribute("communications", communicationService.listAllForBanco());
        model.addAttribute("categories", CommunicationCategory.values());
        model.addAttribute("audiences", AudienceType.values());
        model.addAttribute("groups", recipientGroupQueryService.findAllGroups());
        model.addAttribute("recipientsByChoice", communicationService.recipientsByChoice());
        return VIEW;
    }
}
