package picus.shell.web;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Radice dell'applicazione: chi ha fatto l'accesso va nell'area del suo ruolo, chi non l'ha fatto vede la pagina di
 * benvenuto pubblica (DESIGN.md, Pagina di benvenuto pubblica). La pagina è statica e non legge dati.
 */
@Controller
public class HomeController {

    private static final String WELCOME = "shell/benvenuto";

    /**
     * Area del ruolo per chi ha fatto l'accesso, pagina di benvenuto per gli altri.
     *
     * @param authentication autenticazione corrente; {@code null} o anonima per chi non ha fatto l'accesso
     * @param model modello della vista
     * @return redirect all'area, al login per un ruolo senza area, oppure la pagina di benvenuto
     */
    @GetMapping("/")
    String home(Authentication authentication, Model model) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof org.springframework.security.authentication.AnonymousAuthenticationToken) {
            return welcome(model);
        }
        ShellModelAdvice.Area area = ShellModelAdvice.areaOf(authentication);
        return area != null ? "redirect:" + area.path() : "redirect:/login";
    }

    /**
     * Pagina di benvenuto, visibile a tutti anche dopo l'accesso.
     *
     * @param model modello della vista
     * @return la pagina di benvenuto
     */
    @GetMapping("/benvenuto")
    String welcome(Model model) {
        model.addAttribute("mappa", new MappaBenvenuto());
        return WELCOME;
    }

    /**
     * Informativa privacy e cookie (art. 13 GDPR, #172), pubblica e statica.
     *
     * @return la pagina dell'informativa
     */
    @GetMapping("/privacy")
    String privacy() {
        return "shell/privacy";
    }
}
