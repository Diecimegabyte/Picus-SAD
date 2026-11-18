package picus.requests.web;

import java.util.UUID;
import java.util.EnumMap;
import java.util.List;
import picus.requests.domain.RequestStatus;
import picus.requests.application.RequestDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import picus.catalog.api.CatalogQueryService;
import picus.requests.application.RequestNotFoundException;
import picus.requests.application.RequestService;
import picus.requests.application.OutcomeNotificationService;
import picus.requests.application.SubmitRequestCommand;
import picus.requests.domain.InvalidNoteException;

/** Pagine dell'OPT richiedente; l'organizzazione è ricavata dal caso d'uso. */
@Controller
@RequiredArgsConstructor
@RequestMapping("/opt")
public class OptController {
    private final RequestService requests;
    private final CatalogQueryService catalog;
    private final OutcomeNotificationService notifications;

    @ModelAttribute("unseenCount")
    long unseenCount() { return notifications.unseenCountForOpt(); }

    @GetMapping
    String dashboard() { return "requests/opt"; }

    @GetMapping("/requests")
    String list(Model model) {
        var ownRequests = requests.listForOpt();
        var states = RequestStatus.values();
        var groups = new EnumMap<RequestStatus, List<RequestDetails>>(RequestStatus.class);
        for (var state : states) {
            groups.put(state, ownRequests.stream().filter(request -> request.status() == state).toList());
        }
        model.addAttribute("states", states);
        model.addAttribute("groups", groups);
        model.addAttribute("assigned", requests.listAssignedToCandidate());
        model.addAttribute("banco", false);
        return "requests/list";
    }

    @GetMapping("/requests/new")
    String newRequest(Model model) {
        model.addAttribute("form", new SubmitRequestForm(null, null, ""));
        model.addAttribute("measures", catalog.activeMeasures());
        return "requests/new";
    }

    @PostMapping("/requests")
    String submit(@Valid @ModelAttribute("form") SubmitRequestForm form, BindingResult errors, Model model) {
        if (!errors.hasErrors()) {
            try {
                UUID id = requests.submitRequest(new SubmitRequestCommand(form.measureId(), form.recipientType(), form.note()));
                return "redirect:/opt/requests/" + id;
            } catch (InvalidNoteException e) {
                errors.rejectValue("note", "request.invalid", e.getMessage());
            } catch (IllegalArgumentException e) {
                errors.reject("request.invalid", e.getMessage());
            }
        }
        model.addAttribute("measures", catalog.activeMeasures());
        return "requests/new";
    }

    @GetMapping("/requests/{id}")
    String detail(@PathVariable UUID id, Model model) {
        var request = requests.findForOpt(id).orElseThrow(RequestNotFoundException::new);
        model.addAttribute("request", request);
        model.addAttribute("banco", false);
        return "requests/detail";
    }
}
