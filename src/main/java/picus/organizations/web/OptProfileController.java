package picus.organizations.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import picus.organizations.application.OptChangeProposalService;
import picus.organizations.application.OptProfileView;

/**
 * Pagina "La mia anagrafica" nell'area OPT per consultare i dati dell'ente e proporre
 * modifiche a indirizzo, referente e contatti (US-34, Criteri 1 e 2).
 */
@Controller
@RequestMapping("/opt/profile")
@RequiredArgsConstructor
class OptProfileController {

    private static final String VIEW = "organizations/opt-profile";

    private final OptChangeProposalService proposalService;

    @GetMapping
    String show(Model model) {
        OptProfileView profile = proposalService.currentOptProfile();
        model.addAttribute("profile", profile);
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new OptProfileProposalForm(
                    profile.address(),
                    profile.contactPerson(),
                    profile.contacts() != null ? profile.contacts() : ""));
        }
        return VIEW;
    }

    @PostMapping
    String propose(
            @Valid @ModelAttribute("form") OptProfileProposalForm form,
            BindingResult result,
            Model model) {
        if (!result.hasErrors()) {
            try {
                proposalService.proposeUpdate(form.address(), form.contactPerson(), form.contacts());
                return "redirect:/opt/profile?proposed";
            } catch (IllegalArgumentException e) {
                result.reject("invalid", e.getMessage());
            }
        }
        model.addAttribute("profile", proposalService.currentOptProfile());
        return VIEW;
    }
}