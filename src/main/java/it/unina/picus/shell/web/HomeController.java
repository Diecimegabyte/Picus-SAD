package it.unina.picus.shell.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Pagina iniziale dell'applicazione. Non contiene regole di business.
 */
@Controller
public class HomeController {

    @GetMapping("/")
    String home() {
        return "home";
    }
}
