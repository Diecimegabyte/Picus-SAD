package picus.identity.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Pagina di accesso a PICUS (US-02, Fase C). L'invio del form è gestito da Spring Security. */
@Controller
class LoginController {

    /**
     * Mostra il form di accesso.
     *
     * @return la vista di login
     */
    @GetMapping("/login")
    String login() {
        return "identity/login";
    }
}
