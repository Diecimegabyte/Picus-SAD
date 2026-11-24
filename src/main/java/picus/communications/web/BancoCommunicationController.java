package picus.communications.web;

import jakarta.validation.Valid;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.communications.api.RecipientGroupQueryService;
import picus.communications.application.AttachmentUpload;
import picus.communications.application.CommunicationService;
import picus.communications.application.CreateCommunicationCommand;
import picus.communications.domain.AudienceType;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.RecipientGroupNotFoundException;
import picus.identity.api.IdentityQueryService;

/**
 * Invio e storico delle comunicazioni del Banco con allegati (US-12a, US-13, US-24 AC 3).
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

    @GetMapping
    public String listAndNewForm(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", CreateCommunicationForm.empty());
        }
        return render(model);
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
        try {
            communicationService.createCommunication(new CreateCommunicationCommand(
                    form.title(),
                    form.content(),
                    form.audience(),
                    form.audience() == AudienceType.GRUPPO ? form.groupId() : null,
                    form.excludedIds(),
                    form.category(),
                    identityQueryService.currentUser().userId(),
                    toUploads(attachments)));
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

    private String render(Model model) {
        model.addAttribute("communications", communicationService.listAllForBanco());
        model.addAttribute("categories", CommunicationCategory.values());
        model.addAttribute("audiences", AudienceType.values());
        model.addAttribute("groups", recipientGroupQueryService.findAllGroups());
        model.addAttribute("recipientsByChoice", communicationService.recipientsByChoice());
        return VIEW;
    }
}