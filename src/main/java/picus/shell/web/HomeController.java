package picus.shell.web;

import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Pagina iniziale dell'applicazione. Non contiene regole di business.
 */
@Controller
public class HomeController {
    // Solo stringhe: lo shell non importa i tipi degli altri moduli (ArchUnit).
    private static final Map<String, String[]> AREAS = Map.of(
        "ROLE_OPERATORE_OPT", new String[]{"/opt", "Area OPT"},
        "ROLE_OPERATORE_BANCO", new String[]{"/banco", "Area Banco"},
        "ROLE_OPERATORE_PAGATO_DAL_BANCO", new String[]{"/operatore", "Area operatore"},
        "ROLE_AMMINISTRATORE_ACCOUNT", new String[]{"/admin", "Area account"});

    @GetMapping("/")
    String home(Authentication authentication, Model model) {
        if (authentication == null) {
            return "home";
        }
        authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
            .filter(AREAS::containsKey).findFirst()
            .ifPresent(authority -> {
                model.addAttribute("areaPath", AREAS.get(authority)[0]);
                model.addAttribute("areaLabel", AREAS.get(authority)[1]);
            });
        return "home";
    }
}
