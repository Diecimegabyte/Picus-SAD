package picus.communications.web;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import picus.communications.application.CommunicationService;
import picus.communications.domain.RecipientGroupType;

@Controller
@RequestMapping("/communications")
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
public class RecipientCommunicationController {

    private final CommunicationService communicationService;

    @GetMapping
    public String listForRecipient(Authentication authentication, Model model) {
        RecipientGroupType targetGroup = RecipientGroupType.ALL_OPTS;
        if (authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_OPERATORE_BANCO"))) {
            targetGroup = RecipientGroupType.ALL_OPERATORS;
        }

        model.addAttribute("communications", communicationService.listForRecipientGroup(targetGroup));
        model.addAttribute("targetGroupLabel", targetGroup.label());
        return "communications/recipient-list";
    }
}