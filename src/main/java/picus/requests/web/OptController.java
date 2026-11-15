package picus.requests.web;

import java.util.UUID;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import picus.requests.application.DemoRequestReferences;
import picus.requests.application.RequestNotFoundException;
import picus.requests.application.RequestService;
import picus.requests.application.OutcomeNotificationService;
import picus.requests.application.SubmitRequestCommand;

/** Pagine dell'OPT richiedente; l'organizzazione è ricavata dal caso d'uso. */
@Controller
@RequiredArgsConstructor
@RequestMapping("/opt")
public class OptController {
    private final RequestService requests;
    private final DemoRequestReferences references;
    private final OutcomeNotificationService notifications;

    @ModelAttribute("unseenCount")
    long unseenCount() { return notifications.unseenCountForOpt(); }

    @GetMapping
    String dashboard() { return "requests/opt"; }

    @GetMapping("/requests")
    String list(Model model) {
        model.addAttribute("requests", requests.listForOpt());
        model.addAttribute("banco", false);
        return "requests/list";
    }

    @GetMapping("/requests/new")
    String newRequest(Model model) {
        model.addAttribute("form", new SubmitRequestForm(null, null, ""));
        model.addAttribute("measures", references.measures());
        return "requests/new";
    }

    @PostMapping("/requests")
    String submit(@Valid @ModelAttribute("form") SubmitRequestForm form, BindingResult errors, Model model) {
        if (!errors.hasErrors()) {
            try {
                UUID id = requests.submitRequest(new SubmitRequestCommand(form.measureId(), form.recipientType(), form.note()));
                return "redirect:/opt/requests/" + id;
            } catch (IllegalArgumentException e) {
                errors.reject("request.invalid", e.getMessage());
            }
        }
        model.addAttribute("measures", references.measures());
        return "requests/new";
    }

    @GetMapping("/requests/{id}")
    String detail(@PathVariable UUID id, Model model) {
        model.addAttribute("request", requests.findForOpt(id).orElseThrow(RequestNotFoundException::new));
        model.addAttribute("banco", false);
        return "requests/detail";
    }
}
