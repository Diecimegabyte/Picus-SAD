package picus.requests.web;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import picus.requests.application.OutcomeNotificationService;

/** Area delle notifiche degli esiti, riservata all'OPT destinataria. */
@Controller
@RequiredArgsConstructor
@RequestMapping("/opt/notifications")
public class OutcomeNotificationController {
    private final OutcomeNotificationService notifications;

    @GetMapping
    String list(Model model) {
        var items = notifications.listForOpt();
        model.addAttribute("notifications", items);
        model.addAttribute("unseenCount", items.stream().filter(n -> n.unseen()).count());
        return "requests/notifications";
    }

    @PostMapping("/seen")
    String markAllSeen() {
        notifications.markAllSeen();
        return "redirect:/opt/notifications";
    }

    @PostMapping("/{requestId}/seen")
    String markSeen(@PathVariable UUID requestId) {
        notifications.markSeen(requestId);
        return "redirect:/opt/notifications";
    }
}
