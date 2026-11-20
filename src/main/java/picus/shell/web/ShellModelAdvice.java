package picus.shell.web;

import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Dati della testata comune ({@code templates/fragments/layout.html}): l'area del ruolo, il suo menu, la voce corrente
 * e l'utente che ha fatto l'accesso.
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

    /** L'utente autenticato come lo mostra la testata: nome, iniziali dell'avatar ed etichetta del ruolo. */
    public record User(String name, String initials, String roleLabel) { }

    private static final Map<String, Area> AREAS = Map.of(
        "ROLE_OPERATORE_OPT", new Area("/opt", "La mia area", List.of(
            new Link("/opt", "La mia area"),
            new Link("/opt/requests", "Le mie richieste"),
            new Link("/opt/requests/new", "Nuova richiesta"),
            new Link("/opt/proposals", "Proposte ricevute"),
            new Link("/opt/measures", "Misure e capacità"),
            new Link("/opt/notifications", "Notifiche")), null),
        "ROLE_OPERATORE_BANCO", new Area("/banco", "La mia area", List.of(
            new Link("/banco", "La mia area"),
            new Link("/banco/requests", "Richieste"),
            new Link("/banco/offered-measures", "Offerta delle OPT"),
            new Link("/banco/catalog", "Catalogo misure")), null),
        "ROLE_OPERATORE_PAGATO_DAL_BANCO", new Area("/operatore", "La mia area", List.of(
            new Link("/operatore", "La mia area"),
            new Link("/operatore/proposals", "Proposte ricevute")), null),
        "ROLE_AMMINISTRATORE_ACCOUNT", new Area("/admin", "La mia area", List.of(
            new Link("/admin", "Account e accessi"),
            new Link("/admin/accounts/new-opt", "Nuovo account OPT"),
            new Link("/admin/accounts/new-operator", "Nuovo account operatore")), null));

    private static final Map<String, String> ROLE_LABELS = Map.of(
        "ROLE_OPERATORE_OPT", "OPT",
        "ROLE_OPERATORE_BANCO", "Banco",
        "ROLE_OPERATORE_PAGATO_DAL_BANCO", "Operatore",
        "ROLE_AMMINISTRATORE_ACCOUNT", "Amministrazione account");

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
     * Iniziali per l'avatar: le prime lettere di due parti se il nome ne ha (separate da {@code .}, {@code _} o {@code -}),
     * altrimenti le prime due lettere del nome.
     *
     * @param name nome dell'utente
     * @return iniziali maiuscole, anche vuote se il nome è vuoto
     */
    static String initialsOf(String name) {
        List<String> parts = Arrays.stream(name.split("[._-]")).filter(p -> !p.isEmpty()).toList();
        String initials = parts.size() >= 2
            ? parts.get(0).substring(0, 1) + parts.get(1).substring(0, 1)
            : parts.isEmpty() ? "" : parts.get(0).substring(0, Math.min(2, parts.get(0).length()));
        return initials.toUpperCase(Locale.ROOT);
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

    /**
     * Espone l'utente della testata (menu dell'account) alle pagine di chi ha fatto l'accesso.
     *
     * @param principal utente corrente; {@code null} per chi non ha fatto l'accesso
     * @return utente con iniziali ed etichetta del ruolo, o {@code null}
     */
    @ModelAttribute("shellUser")
    User shellUser(Principal principal) {
        if (!(principal instanceof Authentication authentication)) {
            return null;
        }
        String role = authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
            .filter(ROLE_LABELS::containsKey).findFirst().orElse(null);
        if (role == null) {
            return null;
        }
        String name = authentication.getName();
        return new User(name, initialsOf(name), ROLE_LABELS.get(role));
    }
}
