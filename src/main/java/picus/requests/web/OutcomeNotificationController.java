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
import picus.requests.application.OptNotificationsService;
import picus.requests.application.OutcomeNotificationService;

/** Notifiche dell'OPT: esiti delle richieste e appuntamenti fissati dal Banco (US-42). */
@Controller
@RequiredArgsConstructor
@RequestMapping("/opt/notifications")
public class OutcomeNotificationController {
    private final OutcomeNotificationService notifications;
    private final AppointmentNotificationService appointments;
    private final OptNotificationsService inbox;

    @GetMapping
    String list(Model model) {
        var items = notifications.listForOpt();
        var appointmentItems = appointments.listForCurrentUser();
        model.addAttribute("notifications", items);
        model.addAttribute("appointmentNotices", appointmentItems);
        model.addAttribute("appointmentSeenBase", "/opt/notifications/appointments/");
        model.addAttribute("unseenCount", items.stream().filter(n -> n.unseen()).count()
            + appointmentItems.stream().filter(n -> n.unseen()).count());
        return "requests/notifications";
    }

    @PostMapping("/seen")
    String markAllSeen() {
        inbox.markAllSeen();
        return "redirect:/opt/notifications";
    }

    @PostMapping("/appointments/{id}/seen")
    String markAppointmentSeen(@PathVariable UUID id) {
        appointments.markSeen(id);
        return "redirect:/opt/notifications";
    }

    @PostMapping("/{requestId}/seen")
    String markSeen(@PathVariable UUID requestId) {
        notifications.markSeen(requestId);
        return "redirect:/opt/notifications";
    }
}
