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
 * Pagine dei gruppi di destinatari dell'Operatore del Banco (US-24, AC 1-3).
 *
 * <p>Le pagine stanno sotto {@code /banco/**}, già riservato al ruolo Banco dalla configurazione di
 * sicurezza; {@link PreAuthorize} ripete il controllo sul controller. Le scritture sono POST con token
 * CSRF e seguono il pattern Post-Redirect-Get. Il controller chiama solo {@link RecipientGroupService}
 * (regola 1 di {@code 03-module-view.md} §3).
 */
@Controller
@RequestMapping("/banco/recipient-groups")
@RequiredArgsConstructor
@PreAuthorize("hasRole('OPERATORE_BANCO')")
public class RecipientGroupController {

    private static final String BASE_PATH = "/banco/recipient-groups";
    private static final String FORM_VIEW = "communications/group-form";

    private final RecipientGroupService recipientGroupService;

    /**
     * Elenca i gruppi con destinatari, composizione e numero di componenti.
     *
     * @param model modello della vista
     * @return la vista dell'elenco
     */
    @GetMapping("")
    public String list(Model model) {
        model.addAttribute("groups", recipientGroupService.listAllGroups());
        return "communications/groups-list";
    }

    /**
     * Mostra il form vuoto di un nuovo gruppo.
     *
     * @param targetType destinatari proposti, facoltativo
     * @param compositionType composizione proposta, facoltativa
     * @param model modello della vista
     * @return la vista del form
     */
    @GetMapping("/new")
    public String showCreateForm(
            @RequestParam(value = "targetType", required = false) RecipientGroupType targetType,
            @RequestParam(value = "compositionType", required = false) GroupCompositionType compositionType,
            Model model) {
        model.addAttribute("form", RecipientGroupForm.empty(targetType, compositionType));
        return renderForm(model, null);
    }

    /**
     * Crea il gruppo e apre il suo dettaglio. Con errori ripresenta il form con i dati inseriti.
     *
     * @param form dati del form
     * @param bindingResult esito della validazione
     * @param principal utente autenticato, registrato come autore
     * @param model modello della vista
     * @param redirectAttributes messaggio di esito per la pagina successiva
     * @return il rinvio al dettaglio, oppure il form con gli errori
     */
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
                form.name(), form.description(), form.targetType(), form.compositionType(),
                form.filterTypology(), form.memberIds()), author(principal));
            redirectAttributes.addFlashAttribute("success", "Gruppo \"" + form.name().trim() + "\" creato.");
            return "redirect:" + BASE_PATH + "/" + groupId;
        } catch (IllegalArgumentException ex) {
            reject(bindingResult, ex);
            return renderForm(model, null);
        }
    }

    /**
     * Dettaglio del gruppo con l'anteprima delle esclusioni puntuali (AC 3): gli identificativi in
     * {@code excludeId} vengono tolti dai destinatari effettivi, come farà l'invio di US-12. Il gruppo
     * salvato non cambia; gli identificativi che non appartengono al gruppo sono ignorati.
     *
     * @param id identificativo del gruppo
     * @param excludeId destinatari da escludere nell'anteprima, facoltativi
     * @param model modello della vista
     * @return la vista del dettaglio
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

    /**
     * Mostra il form di modifica con i dati attuali del gruppo.
     *
     * @param id identificativo del gruppo
     * @param model modello della vista
     * @return la vista del form
     */
    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable UUID id, Model model) {
        RecipientGroupDetailsView details = recipientGroupService.getGroupDetails(id);
        model.addAttribute("form", new RecipientGroupForm(
            details.name(), details.description(), details.targetType(), details.compositionType(),
            details.filterTypology(), details.memberIds()));
        return renderForm(model, id);
    }

    /**
     * Salva le modifiche e apre il dettaglio. Con errori ripresenta il form con i dati inseriti.
     *
     * @param id identificativo del gruppo
     * @param form dati del form
     * @param bindingResult esito della validazione
     * @param principal utente autenticato, registrato come autore della modifica
     * @param model modello della vista
     * @param redirectAttributes messaggio di esito per la pagina successiva
     * @return il rinvio al dettaglio, oppure il form con gli errori
     */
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
                form.name(), form.description(), form.targetType(), form.compositionType(),
                form.filterTypology(), form.memberIds()), author(principal));
            redirectAttributes.addFlashAttribute("success", "Gruppo \"" + form.name().trim() + "\" aggiornato.");
            return "redirect:" + BASE_PATH + "/" + id;
        } catch (IllegalArgumentException ex) {
            reject(bindingResult, ex);
            return renderForm(model, id);
        }
    }

    /**
     * Elimina il gruppo. I destinatari (OPT e account) non vengono toccati.
     *
     * @param id identificativo del gruppo
     * @param redirectAttributes messaggio di esito per l'elenco
     * @return il rinvio all'elenco
     */
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        recipientGroupService.deleteGroup(id);
        redirectAttributes.addFlashAttribute("success", "Gruppo eliminato.");
        return "redirect:" + BASE_PATH;
    }

    /**
     * Gruppo inesistente: risponde 404 senza altri dettagli.
     *
     * @return il messaggio di errore
     */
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

    /** Prepara il form: azione, rinvio di «Annulla» e le scelte per entrambe le tipologie di destinatari. */
    private String renderForm(Model model, UUID groupId) {
        String path = groupId == null ? BASE_PATH : BASE_PATH + "/" + groupId;
        model.addAttribute("isNew", groupId == null);
        model.addAttribute("groupId", groupId);
        model.addAttribute("formAction", path);
        model.addAttribute("cancelPath", path);
        model.addAttribute("targetTypes", RecipientGroupType.values());
        model.addAttribute("compositionTypes", GroupCompositionType.values());
        model.addAttribute("typologiesByTarget", recipientGroupService.getAvailableTypologiesByTarget());
        model.addAttribute("recipientsByTarget", recipientGroupService.getAvailableRecipientsByTarget());
        return FORM_VIEW;
    }
}
