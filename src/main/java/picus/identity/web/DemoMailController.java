package picus.identity.web;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.identity.domain.DemoMailbox;

/**
 * Pagina solo per la demo locale ({@code picus.demo.smtp=true}) che mostra le ultime email
 * ricevute dal server SMTP di test su {@code 127.0.0.1:3025}, così il link di reset password
 * resta consultabile senza scriverlo nei log applicativi (#159).
 */
@Controller
@RequestMapping("/demo/mail")
@PreAuthorize("hasRole('AMMINISTRATORE_ACCOUNT')")
@Profile("demo")
@ConditionalOnProperty(name = "picus.demo.smtp", havingValue = "true")
@RequiredArgsConstructor
public class DemoMailController {

    private final DemoMailbox demoMailbox;

    @GetMapping
    String index(Model model) {
        model.addAttribute("messages", demoMailbox.recentMessages());
        return "identity/demo-mail";
    }

    @PostMapping("/clear")
    String clear(RedirectAttributes redirectAttributes) {
        demoMailbox.clear();
        redirectAttributes.addFlashAttribute("success", "Casella SMTP demo svuotata.");
        return "redirect:/demo/mail";
    }
}