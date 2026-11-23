package picus.communications.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.communications.api.RecipientGroupQueryService;
import picus.communications.application.CommunicationService;
import picus.communications.application.CreateCommunicationCommand;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.RecipientGroupType;
import picus.identity.api.IdentityQueryService;

import java.util.UUID;

@Controller
@RequestMapping("/banco/communications")
@PreAuthorize("hasRole('OPERATORE_BANCO')")
@RequiredArgsConstructor
public class BancoCommunicationController {

    private final CommunicationService communicationService;
    private final RecipientGroupQueryService recipientGroupQueryService;
    private final IdentityQueryService identityQueryService;

    @GetMapping
    public String listAndNewForm(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new CreateCommunicationForm());
        }
        model.addAttribute("communications", communicationService.listAllForBanco());
        model.addAttribute("recipientGroups", RecipientGroupType.values());
        model.addAttribute("categories", CommunicationCategory.values());
        model.addAttribute("availableGroups", recipientGroupQueryService.findAllGroups());
        return "communications/banco-list";
    }

    @PostMapping
    public String createCommunication(
            @Valid @ModelAttribute("form") CreateCommunicationForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("communications", communicationService.listAllForBanco());
            model.addAttribute("recipientGroups", RecipientGroupType.values());
            model.addAttribute("categories", CommunicationCategory.values());
            model.addAttribute("availableGroups", recipientGroupQueryService.findAllGroups());
            return "communications/banco-list";
        }

        UUID authorAccountId = identityQueryService.currentUser().userId();

        CreateCommunicationCommand command = new CreateCommunicationCommand(
                form.getTitle(),
                form.getContent(),
                form.getRecipientGroup(),
                form.getSelectedGroupId(),
                form.getExcludedIds(),
                form.getCategory(),
                authorAccountId
        );

        communicationService.createCommunication(command);
        redirectAttributes.addFlashAttribute("successMessage", "Comunicazione pubblicata con successo.");
        return "redirect:/banco/communications";
    }
}