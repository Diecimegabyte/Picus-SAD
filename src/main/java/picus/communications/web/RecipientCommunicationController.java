package picus.communications.web;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import picus.communications.application.CommunicationService;
import picus.communications.domain.RecipientGroupType;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;

import java.util.UUID;

@Controller
@RequestMapping("/communications")
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
public class RecipientCommunicationController {

    private final CommunicationService communicationService;
    private final IdentityQueryService identityQueryService;

    @GetMapping
    public String listForRecipient(Model model) {
        CurrentUser currentUser = identityQueryService.currentUser();
        UUID organizationId = currentUser.organizationId();

        if (organizationId != null) {
            model.addAttribute("communications", communicationService.listForOrganization(organizationId));
            model.addAttribute("targetGroupLabel", "La tua OPT");
        } else {
            // Anche le comunicazioni mandate a un gruppo di operatori che lo comprende (US-24 AC 3).
            model.addAttribute("communications", communicationService.listForOperator(currentUser.userId()));
            model.addAttribute("targetGroupLabel", RecipientGroupType.ALL_OPERATORS.label());
        }

        return "communications/recipient-list";
    }
}