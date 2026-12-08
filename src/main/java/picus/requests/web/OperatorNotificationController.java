package picus.requests.web;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import picus.requests.application.AppointmentNotificationService;

/** Notifiche dell'Operatore pagato dal Banco: gli appuntamenti che il Banco ha fissato per lui (US-42, criterio 6). */
@Controller
@RequiredArgsConstructor
@RequestMapping("/operatore/notifications")
public class OperatorNotificationController {
    private final AppointmentNotificationService appointments;

    @GetMapping
    String list(Model model) {
        var items = appointments.listForCurrentUser();
        model.addAttribute("appointmentNotices", items);
        model.addAttribute("appointmentSeenBase", "/operatore/notifications/appointments/");
        model.addAttribute("unseenCount", items.stream().filter(n -> n.unseen()).count());
        return "requests/notifiche-operatore";
    }

    @PostMapping("/seen")
    String markAllSeen() {
        appointments.markAllSeen();
        return "redirect:/operatore/notifications";
    }

    @PostMapping("/appointments/{id}/seen")
    String markSeen(@PathVariable UUID id) {
        appointments.markSeen(id);
        return "redirect:/operatore/notifications";
    }
}
