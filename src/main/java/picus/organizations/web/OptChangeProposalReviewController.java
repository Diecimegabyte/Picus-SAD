package picus.organizations.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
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
import picus.organizations.application.OptChangeProposalService;
import picus.organizations.application.OrganizationNotFoundException;
import picus.organizations.application.ProposalConflictException;

/**
 * Revisione (confronto prima/dopo, approvazione o rifiuto motivato) delle proposte di modifica
 * dell'anagrafica OPT da parte del Banco o dell'Amministratore Account (US-34, Criteri 2 e 3).
 */
@Controller
@RequiredArgsConstructor
class OptChangeProposalReviewController {

    private final OptChangeProposalService proposalService;

    @ModelAttribute("basePath")
    String basePath(HttpServletRequest request) {
        String uri = request.getRequestURI().substring(request.getContextPath().length());
        return uri.startsWith("/admin") ? "/admin/organizations/proposals" : "/banco/organizations/proposals";
    }

    @ModelAttribute("menuBadges")
    Map<String, Long> menuBadges(@ModelAttribute("basePath") String basePath) {
        long pending = proposalService.countPendingProposals();
        return pending > 0 ? Map.of(basePath, pending) : Map.of();
    }

    @GetMapping({"/banco/organizations/proposals", "/admin/organizations/proposals"})
    String list(Model model) {
        model.addAttribute("proposals", proposalService.pendingProposals());
        return "organizations/proposals-list";
    }

    @GetMapping({"/banco/organizations/proposals/{id}", "/admin/organizations/proposals/{id}"})
    String review(@PathVariable UUID id, Model model) {
        model.addAttribute("proposal", proposalService.proposalDetails(id));
        if (!model.containsAttribute("rejectForm")) {
            model.addAttribute("rejectForm", new ProposalRejectForm(""));
        }
        return "organizations/proposal-review";
    }

    @PostMapping({"/banco/organizations/proposals/{id}/approve", "/admin/organizations/proposals/{id}/approve"})
    String approve(@PathVariable UUID id, @ModelAttribute("basePath") String basePath) {
        proposalService.approve(id);
        return "redirect:" + basePath + "?approved";
    }

    @PostMapping({"/banco/organizations/proposals/{id}/reject", "/admin/organizations/proposals/{id}/reject"})
    String reject(
            @PathVariable UUID id,
            @Valid @ModelAttribute("rejectForm") ProposalRejectForm rejectForm,
            BindingResult result,
            @ModelAttribute("basePath") String basePath,
            Model model) {
        if (result.hasErrors()) {
            model.addAttribute("proposal", proposalService.proposalDetails(id));
            return "organizations/proposal-review";
        }
        proposalService.reject(id, rejectForm.reason());
        return "redirect:" + basePath + "?rejected";
    }

    @ExceptionHandler({ProposalConflictException.class, ObjectOptimisticLockingFailureException.class})
    String conflict(HttpServletRequest request) {
        String uri = request.getRequestURI().substring(request.getContextPath().length());
        String base = uri.startsWith("/admin") ? "/admin/organizations/proposals" : "/banco/organizations/proposals";
        return "redirect:" + base + "?conflict";
    }

    @ExceptionHandler({OrganizationNotFoundException.class, IllegalArgumentException.class})
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseBody
    String notFound(RuntimeException ex) {
        return ex.getMessage();
    }
}