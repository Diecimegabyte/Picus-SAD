package picus.shell.web;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Pagina iniziale dell'applicazione. Non contiene regole di business.
 */
@Controller
public class HomeController {
    @GetMapping("/")
    String home(Authentication authentication, Model model) {
        ShellModelAdvice.Area area = ShellModelAdvice.areaOf(authentication);
        if (area != null) {
            model.addAttribute("areaPath", area.path());
            model.addAttribute("areaLabel", area.label());
        }
        return "home";
    }
}
