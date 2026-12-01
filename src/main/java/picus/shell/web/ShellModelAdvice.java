package picus.shell.web;

import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import picus.communications.api.CommunicationInboxQueryService;
import picus.requests.api.PendingWork;
import picus.requests.api.PendingWorkQueryService;

/**
 * Dati della testata comune ({@code templates/fragments/layout.html}): l'area del ruolo, il suo menu, la voce corrente,
 * l'utente che ha fatto l'accesso e i contatori del lavoro in attesa.
 *
 * <p>Legge gli altri moduli solo tramite il loro package {@code api} (ArchUnit): lo shell non importa i loro tipi interni.
 */
@ControllerAdvice
public class ShellModelAdvice {

    private final ObjectProvider<PendingWorkQueryService> pendingWork;
    private final ObjectProvider<CommunicationInboxQueryService> inbox;

    /**
     * I servizi dei conteggi sono opzionali: le slice di test web che non li caricano ottengono menu senza contatori.
     *
     * @param pendingWork fornitore del servizio dei conteggi delle richieste, se presente
     * @param inbox fornitore del conteggio delle comunicazioni non lette (ADR-010 §5), se presente
     */
    ShellModelAdvice(ObjectProvider<PendingWorkQueryService> pendingWork,
            ObjectProvider<CommunicationInboxQueryService> inbox) {
        this.pendingWork = pendingWork;
        this.inbox = inbox;
    }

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

    /** L'utente autenticato come lo mostra la testata: nome, iniziali dell'avatar, etichetta del ruolo e saluto. */
    public record User(String name, String initials, String roleLabel, String greeting) { }

    /**
     * Saluto per l'ora del giorno: mattina dalle 5 alle 13:59, pomeriggio dalle 14 alle 17:59, sera nel resto.
     *
     * @param hour ora del giorno, da 0 a 23
     * @return saluto in italiano
     */
    static String greetingFor(int hour) {
        if (hour >= 5 && hour < 14) {
            return "Buongiorno";
        }
        return hour >= 14 && hour < 18 ? "Buon pomeriggio" : "Buonasera";
    }

    private static final Map<String, Area> AREAS = Map.of(
        "ROLE_OPERATORE_OPT", new Area("/opt", "La mia area", List.of(
            new Link("/opt", "La mia area"),
            new Link("/opt/requests", "Le mie richieste"),
            new Link("/opt/requests/new", "Nuova richiesta"),
            new Link("/opt/proposals", "Proposte ricevute"),
            new Link("/opt/history", "Storico"),
            new Link("/opt/measures", "Misure e capacità"),
            new Link("/opt/reporting/section-one", "Dati quantitativi"),
            new Link("/opt/notifications", "Notifiche"),
            new Link("/communications", "Comunicazioni")), null),
        "ROLE_OPERATORE_BANCO", new Area("/banco", "La mia area", List.of(
            new Link("/banco", "La mia area"),
            new Link("/banco/requests", "Richieste"),
            new Link("/banco/history", "Storico"),
            new Link("/banco/offered-measures", "Offerta delle OPT"),
            new Link("/banco/operators", "Operatori"),
            new Link("/banco/reporting/section-one", "Dati quantitativi OPT"),
            new Link("/banco/reporting/sheets", "Schede operatori"),
            new Link("/banco/catalog", "Catalogo misure"),
            new Link("/banco/communications", "Comunicazioni"),
            new Link("/banco/recipient-groups", "Gruppi destinatari")), null),
        "ROLE_OPERATORE_PAGATO_DAL_BANCO", new Area("/operatore", "La mia area", List.of(
            new Link("/operatore", "La mia area"),
            new Link("/operatore/proposals", "Proposte ricevute"),
            new Link("/operatore/reporting/sheet", "Scheda trimestrale"),
            new Link("/operatore/history", "Storico"),
            new Link("/communications", "Comunicazioni")), null),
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
     * Contatori del menu: per ogni voce con lavoro in attesa (solo se maggiore di zero) il numero da mostrare.
     *
     * @param principal utente corrente; {@code null} per chi non ha fatto l'accesso
     * @return contatori per percorso di voce, vuoti se non ci sono o il servizio non è presente
     */
    @ModelAttribute("shellBadges")
    Map<String, Long> shellBadges(Principal principal) {
        Area area = principal instanceof Authentication authentication ? areaOf(authentication) : null;
        PendingWorkQueryService service = pendingWork.getIfAvailable();
        if (area == null || service == null) {
            return Map.of();
        }
        PendingWork work;
        try {
            work = service.forCurrentUser();
        } catch (AuthenticationCredentialsNotFoundException absent) {
            // Account assente dal database: i contatori sono accessori, la pagina si apre senza.
            return Map.of();
        }
        CommunicationInboxQueryService inboxService = inbox.getIfAvailable();
        long unreadCommunications;
        try {
            unreadCommunications = inboxService == null ? 0 : inboxService.countUnreadForCurrentUser();
        } catch (AuthenticationCredentialsNotFoundException absent) {
            unreadCommunications = 0;
        }
        Map<String, Long> counts = Map.of(
            "/banco/requests", work.submittedInQueue(),
            "/opt/proposals", work.pendingProposals(),
            "/operatore/proposals", work.pendingProposals(),
            "/opt/notifications", work.unseenOutcomes(),
            "/communications", unreadCommunications);
        Set<String> paths = area.links().stream().map(Link::path).collect(Collectors.toSet());
        return counts.entrySet().stream()
            .filter(e -> e.getValue() > 0 && paths.contains(e.getKey()))
            .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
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
        String greeting = greetingFor(LocalTime.now(ZoneId.of("Europe/Rome")).getHour());
        return new User(name, initialsOf(name), ROLE_LABELS.get(role), greeting);
    }
}
