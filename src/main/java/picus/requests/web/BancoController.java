package picus.requests.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Pagina iniziale dell'area riservata, senza accesso a dati di altre aree. */
@Controller
public class BancoController {
    @GetMapping("/banco")
    String dashboard() {
        return "requests/banco";
    }
}
