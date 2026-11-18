package picus.shell.web;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Reindirizza la radice dell'applicazione direttamente all'area del ruolo autenticato.
 */
@Controller
public class HomeController {

    @GetMapping("/")
    String home(Authentication authentication) {
        ShellModelAdvice.Area area = ShellModelAdvice.areaOf(authentication);
        return area != null ? "redirect:" + area.path() : "redirect:/login";
    }
}