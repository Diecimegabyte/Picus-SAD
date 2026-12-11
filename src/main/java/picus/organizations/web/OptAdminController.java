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
import picus.organizations.application.OrganizationConflictException;
import picus.organizations.application.OrganizationNotFoundException;

/**
 * Modifica dell'anagrafica di una OPT da parte dell'Amministratore Account (US-01, US-34).
 */
@Controller
@RequiredArgsConstructor
class OptAdminController {

    private static final String VIEW = "organizations/opt-edit";

    private final OptRegistryService optRegistry;
    private final OptChangeProposalService proposalService;
    private final MunicipalityDirectory directory;

    @GetMapping("/admin/organizations/{id}/edit")
    String showForm(@PathVariable UUID id, Model model) {
        OptDetails details = optRegistry.details(id);
        model.addAttribute("details", details);
        model.addAttribute("pendingProposal", proposalService.pendingProposalForOrganization(id).orElse(null));
        model.addAttribute("form", new OptForm(
                details.version(), details.name(), details.municipalityCode(), details.address(),
                details.taxCode(), details.contactPerson(), details.contacts(), details.category()));
        model.addAttribute("categories", OptForm.SUGGESTED_CATEGORIES);
        model.addAttribute("comuniPerProvincia", directory.byProvince());
        return VIEW;
    }

    @PostMapping("/admin/organizations/{id}")
    String update(@PathVariable UUID id, @Valid @ModelAttribute("form") OptForm form, BindingResult result,
                  Model model) {
        if (!result.hasErrors()) {
            try {
                optRegistry.update(id, form.version(), form.name(), form.municipalityCode(), form.address(),
                        form.taxCode(), form.contactPerson(), form.contacts(), form.category());
                return "redirect:/admin?optUpdated";
            } catch (OrganizationConflictException e) {
                OptDetails fresh = optRegistry.details(id);
                model.addAttribute("conflictError", e.getMessage());
                model.addAttribute("details", fresh);
                model.addAttribute("form", new OptForm(
                        fresh.version(), fresh.name(), fresh.municipalityCode(), fresh.address(),
                        fresh.taxCode(), fresh.contactPerson(), fresh.contacts(), fresh.category()));
                model.addAttribute("pendingProposal", proposalService.pendingProposalForOrganization(id).orElse(null));
                model.addAttribute("categories", OptForm.SUGGESTED_CATEGORIES);
                model.addAttribute("comuniPerProvincia", directory.byProvince());
                return VIEW;
            } catch (IllegalArgumentException e) {
                result.reject("invalid", e.getMessage());
            }
        }
        OptDetails current = optRegistry.details(id);
        model.addAttribute("details", current);
        if (form.version() == null) {
            model.addAttribute("conflictError", "Versione del modulo mancante: ricarica il modulo e riprova.");
            model.addAttribute("form", new OptForm(
                    current.version(), current.name(), current.municipalityCode(), current.address(),
                    current.taxCode(), current.contactPerson(), current.contacts(), current.category()));
        }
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