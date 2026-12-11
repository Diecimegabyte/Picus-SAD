package picus.organizations.web;

import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.application.OptChangeProposalService;
import picus.organizations.application.OptDetails;
import picus.organizations.application.OptRegistryService;
import picus.organizations.application.OrganizationNotFoundException;

/**
 * Modifica dell'anagrafica di una OPT da parte dell'Amministratore Account (US-01, US-34).
 *
 * <p>La pagina è sotto {@code /admin/**}, riservata all'Amministratore Account (ADR-005). La creazione
 * dell'OPT avviene insieme al suo account, nell'area account del modulo {@code identity}.
 */
@Controller
@RequiredArgsConstructor
class OptAdminController {

    private static final String VIEW = "organizations/opt-edit";

    private final OptRegistryService optRegistry;
    private final OptChangeProposalService proposalService;
    private final MunicipalityDirectory directory;

    /**
     * Mostra il form con l'anagrafica attuale e l'eventuale proposta pendente dell'OPT.
     *
     * @param id identificativo dell'OPT
     * @param model modello della vista
     * @return la vista di modifica
     */
    @GetMapping("/admin/organizations/{id}/edit")
    String showForm(@PathVariable UUID id, Model model) {
        OptDetails details = optRegistry.details(id);
        model.addAttribute("details", details);
        model.addAttribute("pendingProposal", proposalService.pendingProposalForOrganization(id).orElse(null));
        model.addAttribute("form", new OptForm(
                details.name(), details.municipalityCode(), details.address(), details.taxCode(),
                details.contactPerson(), details.contacts(), details.category()));
        model.addAttribute("categories", OptForm.SUGGESTED_CATEGORIES);
        model.addAttribute("comuniPerProvincia", directory.byProvince());
        return VIEW;
    }

    /**
     * Salva l'anagrafica modificata.
     *
     * @param id identificativo dell'OPT
     * @param form dati del form
     * @param result esito della validazione
     * @param model modello della vista
     * @return la vista in caso di errore, altrimenti il ritorno all'elenco degli account
     */
    @PostMapping("/admin/organizations/{id}")
    String update(@PathVariable UUID id, @Valid @ModelAttribute("form") OptForm form, BindingResult result,
                  Model model) {
        if (!result.hasErrors()) {
            try {
                optRegistry.update(id, form.name(), form.municipalityCode(), form.address(), form.taxCode(),
                        form.contactPerson(), form.contacts(), form.category());
                return "redirect:/admin?optUpdated";
            } catch (IllegalArgumentException e) {
                result.reject("invalid", e.getMessage());
            }
        }
        model.addAttribute("details", optRegistry.details(id));
        model.addAttribute("pendingProposal", proposalService.pendingProposalForOrganization(id).orElse(null));
        model.addAttribute("categories", OptForm.SUGGESTED_CATEGORIES);
        model.addAttribute("comuniPerProvincia", directory.byProvince());
        return VIEW;
    }

    @ExceptionHandler(OrganizationNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseBody
    String notFound() {
        return "OPT non trovata.";
    }
}