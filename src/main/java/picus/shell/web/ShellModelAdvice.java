package picus.shell.web;

import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Dati della testata comune ({@code templates/fragments/layout.html}): l'area del ruolo, il suo menu e la voce corrente.
 *
 * <p>Solo stringhe: lo shell non importa i tipi degli altri moduli (ArchUnit).
 */
@ControllerAdvice
public class ShellModelAdvice {

    /** Una voce di menu: percorso ed etichetta. */
    public record Link(String path, String label) { }

    /** L'area del ruolo corrente, con le voci del menu e quella che contiene la pagina aperta. */
    public record Area(String path, String label, List<Link> links, String currentPath) {

        /**
         * Dice se la voce è quella della pagina aperta.
         *
         * @param link voce del menu
         * @return true se la voce è la corrente
         */
        public boolean isCurrent(Link link) {
            return link.path().equals(currentPath);
        }
    }

    private static final Map<String, Area> AREAS = Map.of(
        "ROLE_OPERATORE_OPT", new Area("/opt", "Area OPT", List.of(
            new Link("/opt/requests", "Le mie richieste"),
            new Link("/opt/requests/new", "Nuova richiesta"),
            new Link("/opt/proposals", "Proposte ricevute"),
            new Link("/opt/measures", "Misure e capacità"),
            new Link("/opt/notifications", "Notifiche")), null),
        "ROLE_OPERATORE_BANCO", new Area("/banco", "Area Banco", List.of(
            new Link("/banco/requests", "Richieste"),
            new Link("/banco/offered-measures", "Offerta delle OPT"),
            new Link("/banco/catalog", "Catalogo misure")), null),
        "ROLE_OPERATORE_PAGATO_DAL_BANCO", new Area("/operatore", "Area operatore", List.of(
            new Link("/operatore/proposals", "Proposte ricevute")), null),
        "ROLE_AMMINISTRATORE_ACCOUNT", new Area("/admin", "Area account", List.of(
            new Link("/admin", "Account"),
            new Link("/admin/accounts/new-opt", "Nuovo account OPT"),
            new Link("/admin/accounts/new-operator", "Nuovo account operatore")), null));

    /**
     * Area del ruolo dell'utente autenticato, o {@code null} per chi non ha fatto l'accesso.
     *
     * @param authentication autenticazione corrente, se presente
     * @return area del ruolo, senza voce corrente
     */
    static Area areaOf(Authentication authentication) {
        if (authentication == null) {
            return null;
        }
        return authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
            .filter(AREAS::containsKey).findFirst().map(AREAS::get).orElse(null);
    }

    /**
     * Espone l'area a ogni pagina. La voce corrente è la più lunga che è prefisso del percorso aperto.
     *
     * @param principal utente corrente; {@code null} per chi non ha fatto l'accesso
     * @param request richiesta corrente
     * @return area con la voce corrente, o {@code null}
     */
    @ModelAttribute("shellArea")
    Area shellArea(Principal principal, HttpServletRequest request) {
        Area area = principal instanceof Authentication authentication ? areaOf(authentication) : null;
        if (area == null) {
            return null;
        }
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String current = area.links().stream().map(Link::path)
            .filter(p -> path.equals(p) || path.startsWith(p + "/"))
            .max(Comparator.comparingInt(String::length)).orElse(null);
        return new Area(area.path(), area.label(), area.links(), current);
    }
}
