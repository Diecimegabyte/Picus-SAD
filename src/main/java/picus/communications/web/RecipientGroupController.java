package picus.communications.web;

import jakarta.validation.Valid;
import java.security.Principal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.communications.api.GroupCompositionType;
import picus.communications.api.RecipientGroupType;
import picus.communications.api.ResolvedRecipientView;
import picus.communications.application.CreateRecipientGroupCommand;
import picus.communications.application.RecipientGroupDetailsView;
import picus.communications.application.RecipientGroupService;
import picus.communications.application.UpdateRecipientGroupCommand;
import picus.communications.domain.DuplicateRecipientGroupNameException;
import picus.communications.domain.RecipientGroupNotFoundException;

/**
 * Gestione dei gruppi di destinatari riservata all'Operatore del Banco (US-24, AC 1-3).
 *
 * <p>Tutte le richieste richiedono il ruolo {@code OPERATORE_BANCO}. Le modifiche seguono
 * il pattern Post-Redirect-Get e sono protette da token CSRF.
 */
@Controller
@RequestMapping("/banco/recipient-groups")
@RequiredArgsConstructor
@PreAuthorize("hasRole('OPERATORE_BANCO')")
public class RecipientGroupController {

    private static final String FORM_VIEW = "communications/group-form";

    private final RecipientGroupService recipientGroupService;

    @GetMapping("")
    public String list(Model model) {
        model.addAttribute("groups", recipientGroupService.listAllGroups());
        return "communications/groups-list";
    }

    @GetMapping("/new")
    public String showCreateForm(
            @RequestParam(value = "targetType", required = false) RecipientGroupType targetType,
            @RequestParam(value = "compositionType", required = false) GroupCompositionType compositionType,
            Model model) {
        RecipientGroupForm form = new RecipientGroupForm();
        if (targetType != null) {
            form.setTargetType(targetType);
        }
        if (compositionType != null) {
            form.setCompositionType(compositionType);
        }
        model.addAttribute("form", form);
        return renderForm(model, null);
    }

    @PostMapping("")
    public String create(
            @Valid @ModelAttribute("form") RecipientGroupForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        form.validate(bindingResult);
        if (bindingResult.hasErrors()) {
            return renderForm(model, null);
        }
        try {
            UUID groupId = recipientGroupService.createGroup(new CreateRecipientGroupCommand(
                form.getName(),
                form.getDescription(),
                form.getTargetType(),
                form.getCompositionType(),
                form.getFilterTypology(),
                form.getMemberIds()), author(principal));
            redirectAttributes.addFlashAttribute("success", "Gruppo \"" + form.getName().trim() + "\" creato.");
            return "redirect:/banco/recipient-groups/" + groupId;
        } catch (IllegalArgumentException ex) {
            reject(bindingResult, ex);
            return renderForm(model, null);
        }
    }

    /**
     * Dettaglio del gruppo con l'anteprima delle esclusioni puntuali (AC 3): gli identificativi in
     * {@code excludeId} vengono tolti dai destinatari effettivi, come farà l'invio di US-12.
     */
    @GetMapping("/{id}")
    public String showDetail(
            @PathVariable UUID id,
            @RequestParam(value = "excludeId", required = false) List<UUID> excludeId,
            Model model) {
        RecipientGroupDetailsView details = recipientGroupService.getGroupDetails(id);
        Set<UUID> excluded = new HashSet<>(excludeId != null ? excludeId : List.of());
        excluded.retainAll(details.resolvedRecipients().stream().map(ResolvedRecipientView::recipientId).toList());
        model.addAttribute("group", details);
        model.addAttribute("excludedIds", excluded);
        model.addAttribute("effectiveCount", details.resolvedRecipients().size() - excluded.size());
        return "communications/group-detail";
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable UUID id, Model model) {
        RecipientGroupDetailsView details = recipientGroupService.getGroupDetails(id);
        model.addAttribute("form", new RecipientGroupForm(
            details.name(),
            details.description(),
            details.targetType(),
            details.compositionType(),
            details.filterTypology(),
            details.memberIds()));
        return renderForm(model, id);
    }

    @PostMapping("/{id}")
    public String update(
            @PathVariable UUID id,
            @Valid @ModelAttribute("form") RecipientGroupForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        form.validate(bindingResult);
        if (bindingResult.hasErrors()) {
            return renderForm(model, id);
        }
        try {
            recipientGroupService.updateGroup(id, new UpdateRecipientGroupCommand(
                form.getName(),
                form.getDescription(),
                form.getTargetType(),
                form.getCompositionType(),
                form.getFilterTypology(),
                form.getMemberIds()), author(principal));
            redirectAttributes.addFlashAttribute("success", "Gruppo \"" + form.getName().trim() + "\" aggiornato.");
            return "redirect:/banco/recipient-groups/" + id;
        } catch (IllegalArgumentException ex) {
            reject(bindingResult, ex);
            return renderForm(model, id);
        }
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        recipientGroupService.deleteGroup(id);
        redirectAttributes.addFlashAttribute("success", "Gruppo eliminato.");
        return "redirect:/banco/recipient-groups";
    }

    @ExceptionHandler(RecipientGroupNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseBody
    public String notFound() {
        return "Gruppo di destinatari non trovato.";
    }

    /** Nome duplicato sul campo nome; ogni altra regola violata come errore del form. */
    private static void reject(BindingResult bindingResult, IllegalArgumentException ex) {
        if (ex instanceof DuplicateRecipientGroupNameException) {
            bindingResult.rejectValue("name", "Duplicate", ex.getMessage());
        } else {
            bindingResult.reject("Invalid", ex.getMessage());
        }
    }

    private static String author(Principal principal) {
        return principal != null ? principal.getName() : "operatore-banco";
    }

    private String renderForm(Model model, UUID groupId) {
        model.addAttribute("isNew", groupId == null);
        model.addAttribute("groupId", groupId);
        model.addAttribute("formAction", groupId == null ? "/banco/recipient-groups" : "/banco/recipient-groups/" + groupId);
        model.addAttribute("cancelPath", groupId == null ? "/banco/recipient-groups" : "/banco/recipient-groups/" + groupId);
        model.addAttribute("targetTypes", RecipientGroupType.values());
        model.addAttribute("compositionTypes", GroupCompositionType.values());
        model.addAttribute("typologiesByTarget", recipientGroupService.getAvailableTypologiesByTarget());
        model.addAttribute("recipientsByTarget", recipientGroupService.getAvailableRecipientsByTarget());
        return FORM_VIEW;
    }
}
