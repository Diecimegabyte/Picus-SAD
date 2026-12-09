package picus.communications.web;

import jakarta.validation.Valid;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.communications.api.RecipientGroupQueryService;
import picus.communications.application.AttachmentUpload;
import picus.communications.application.CommunicationIdConflictException;
import picus.communications.application.CommunicationService;
import picus.communications.application.CommunicationSummaryView;
import picus.communications.application.ReadReceiptCsv;
import picus.communications.application.BancoCommunicationDetailView;
import picus.communications.application.CreateCommunicationCommand;
import picus.communications.domain.AudienceType;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.RecipientGroupNotFoundException;
import picus.identity.api.IdentityQueryService;

/**
 * Invio e storico delle comunicazioni del Banco con allegati (US-12a, US-13, US-24 AC 3) e stato di lettura di
 * ogni comunicazione inviata (US-14). Il form si può aprire precompilato, per il sollecito delle schede (US-18 AC 2).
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
     * Storico e form di invio. I parametri facoltativi precompilano il form, così un'altra pagina può proporre
     * una comunicazione che il Banco rilegge e invia (sollecito della dashboard delle schede, US-18 AC 2).
     *
     * @param title oggetto proposto
     * @param content testo proposto
     * @param category tipologia proposta
     * @param audience scelta dei destinatari proposta
     * @param selectedIds operatori da spuntare con {@link AudienceType#OPERATORI_SCELTI}
     * @param model modello della vista
     * @return la vista con storico e form
     */
    @GetMapping
    public String listAndNewForm(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String content,
            @RequestParam(required = false) CommunicationCategory category,
            @RequestParam(required = false) AudienceType audience,
            @RequestParam(required = false) Set<UUID> selectedIds,
            Model model) {
        if (!model.containsAttribute("form")) {
            boolean prefilled = title != null || content != null || category != null || audience != null || selectedIds != null;
            model.addAttribute("form", prefilled
                    ? CreateCommunicationForm.prefilled(title, content, category, audience, selectedIds)
                    : CreateCommunicationForm.empty());
        }
        return render(model);
    }

    /**
     * Come {@link #listAndNewForm}, ma con i dati della proposta nel corpo di una POST. Serve quando i destinatari
     * sono molti: in un URL centinaia di identificativi superano il limite delle intestazioni del server (US-18).
     * Non salva e non invia nulla: mostra solo il form già compilato, che il Banco rilegge e invia.
     *
     * @param title oggetto proposto
     * @param content testo proposto
     * @param category tipologia proposta
     * @param audience scelta dei destinatari proposta
     * @param selectedIds operatori da spuntare con {@link AudienceType#OPERATORI_SCELTI}
     * @param model modello della vista
     * @return la vista con storico e form già compilato
     */
    @PostMapping("/prefill")
    public String prefilledForm(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String content,
            @RequestParam(required = false) CommunicationCategory category,
            @RequestParam(required = false) AudienceType audience,
            @RequestParam(required = false) Set<UUID> selectedIds,
            Model model) {
        model.addAttribute("form", CreateCommunicationForm.prefilled(title, content, category, audience, selectedIds));
        return render(model);
    }

    /**
     * Dettaglio di una comunicazione inviata: percentuale di lettura, destinatari che non hanno ancora confermato
     * e registro di aperture e conferme (US-14). Di sola lettura.
     *
     * @param id comunicazione
     * @param model modello della vista
     * @return la vista del dettaglio
     */
    /**
     * Scheda «Inviate» (DESIGN.md, Schede di sezione): tutte le comunicazioni del Banco con lo stato di lettura.
     *
     * @param model modello della vista
     * @return la vista dello storico
     */
    @GetMapping("/sent")
    public String sent(Model model) {
        List<CommunicationSummaryView> communications = communicationService.listAllForBanco();
        model.addAttribute("communications", communications);
        model.addAttribute("sentCount", communications.size());
        model.addAttribute("groups", recipientGroupQueryService.findAllGroups());
        model.addAttribute("readingStats", communicationService.readingStats(
                communications.stream().map(CommunicationSummaryView::id).toList()));
        return "communications/banco-sent";
    }

    /**
     * Registro di lettura in CSV (US-14, #149): stesse righe della tabella del dettaglio, solo per il Banco.
     *
     * @param id comunicazione
     * @return il file CSV da scaricare
     */
    @GetMapping("/{id}/receipts.csv")
    public org.springframework.http.ResponseEntity<byte[]> receiptsCsv(@PathVariable UUID id) {
        BancoCommunicationDetailView detail = communicationService.detailForBanco(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comunicazione non trovata."));
        return org.springframework.http.ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                        org.springframework.http.ContentDisposition.attachment().filename("registro-lettura.csv").build().toString())
                .body(ReadReceiptCsv.of(detail.receipts()));
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable UUID id, Model model) {
        model.addAttribute("communication", communicationService.detailForBanco(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comunicazione non trovata.")));
        model.addAttribute("sentCount", communicationService.listAllForBanco().size());
        model.addAttribute("groups", recipientGroupQueryService.findAllGroups());
        return "communications/banco-detail";
    }

    @PostMapping
    public String createCommunication(
            @Valid @ModelAttribute("form") CreateCommunicationForm form,
            BindingResult bindingResult,
            @RequestParam(value = "attachments", required = false) List<MultipartFile> attachments,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        form.validate(bindingResult);
        if (bindingResult.hasErrors()) {
            return render(model);
        }
        CreateCommunicationCommand command = new CreateCommunicationCommand(
                form.title(),
                form.content(),
                form.audience(),
                form.audience() == AudienceType.GRUPPO ? form.groupId() : null,
                form.excludedIds(),
                form.category(),
                identityQueryService.currentUser().userId(),
                toUploads(attachments),
                form.communicationId(),
                form.choosesOneByOne() ? form.selectedIds() : Set.of(),
                form.contentFormat());
        try {
            try {
                communicationService.createCommunication(command);
            } catch (DataIntegrityViolationException ex) {
                // Due richieste con lo stesso id arrivate insieme: la prima ha salvato, questa è la copia se i dati coincidono.
                if (!communicationService.isAlreadySent(command)) {
                    throw ex;
                }
            }
        } catch (CommunicationIdConflictException ex) {
            // L'id è già usato da un invio con altri dati: è una nuova composizione, si ripropone con un id nuovo.
            CreateCommunicationForm retry = form.withNewCommunicationId();
            BindingResult retryResult = new BeanPropertyBindingResult(retry, "form");
            // shortcut: i file non si conservano tra due richieste, si chiede di riselezionarli; conservarli se il caso diventa frequente.
            retryResult.reject("AlreadySent", "Una comunicazione con questo invio risulta già inviata con dati diversi "
                    + "(testo, destinatari o allegati). Controlla l'elenco qui sotto: se vuoi inviare anche questa, "
                    + (command.attachments().isEmpty()
                            ? "premi di nuovo «Invia»."
                            : "seleziona di nuovo gli allegati, che non vengono conservati, e poi premi «Invia»."));
            model.addAttribute("form", retry);
            model.addAttribute(BindingResult.MODEL_KEY_PREFIX + "form", retryResult);
            return render(model);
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

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String handleMaxUploadSize(RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error",
                "Uno o più allegati superano la dimensione massima consentita di 10 MB.");
        return "redirect:/banco/communications";
    }

    private static List<AttachmentUpload> toUploads(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            return List.of();
        }
        List<AttachmentUpload> uploads = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file == null || (file.isEmpty() && (file.getOriginalFilename() == null || file.getOriginalFilename().isBlank()))) {
                continue;
            }
            try {
                uploads.add(new AttachmentUpload(
                        file.getOriginalFilename(),
                        file.getContentType(),
                        file.getSize(),
                        file.getBytes()));
            } catch (IOException e) {
                throw new UncheckedIOException("Errore durante la lettura del file caricato.", e);
            }
        }
        return List.copyOf(uploads);
    }

    /** Scheda «Scrivi»: solo il form, con i conteggi delle altre due schede. */
    private String render(Model model) {
        model.addAttribute("sentCount", communicationService.listAllForBanco().size());
        model.addAttribute("categories", CommunicationCategory.values());
        model.addAttribute("audiences", AudienceType.values());
        model.addAttribute("groups", recipientGroupQueryService.findAllGroups());
        model.addAttribute("recipientsByChoice", communicationService.recipientsByChoice());
        model.addAttribute("selectableOperators", communicationService.selectableOperators());
        model.addAttribute("selectableOpts", communicationService.selectableOpts());
        return VIEW;
    }
}