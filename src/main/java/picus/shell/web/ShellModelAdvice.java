package picus.shell.web;

import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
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
 * <p>Legge solo {@code requests.api} e {@code communications.api} (elenco chiuso, verificato da ArchUnit). Un altro modulo
 * che vuole un contatore nel menu lo mette da sé nella pagina, nell'attributo {@code menuBadges}: lo shell lo mostra senza
 * sapere da chi arriva (#211).
 */
@ControllerAdvice
public class ShellModelAdvice {

    private final ObjectProvider<PendingWorkQueryService> pendingWork;
    private final ObjectProvider<CommunicationInboxQueryService> inbox;
    private final boolean demoSmtpEnabled;

    /**
     * I servizi dei conteggi sono opzionali: le slice di test web che non li caricano ottengono menu senza contatori.
     *
     * @param pendingWork fornitore del servizio dei conteggi delle richieste, se presente
     * @param inbox fornitore del conteggio delle comunicazioni non lette (ADR-010 §5), se presente
     * @param demoSmtpEnabled {@code true} quando la casella SMTP demo ({@code /demo/mail}) è attiva
     */
    @Autowired
    ShellModelAdvice(ObjectProvider<PendingWorkQueryService> pendingWork,
                     ObjectProvider<CommunicationInboxQueryService> inbox,
                     @Value("${picus.demo.smtp:false}") boolean demoSmtpEnabled) {
        this.pendingWork = pendingWork;
        this.inbox = inbox;
        this.demoSmtpEnabled = demoSmtpEnabled;
    }

    ShellModelAdvice(ObjectProvider<PendingWorkQueryService> pendingWork,
                     ObjectProvider<CommunicationInboxQueryService> inbox) {
        this(pendingWork, inbox, false);
    }

    /**
     * Una voce di menu (DESIGN.md, Guscio delle aree).
     *
     * @param path percorso della pagina
     * @param label nome nel menu laterale
     * @param icon nome dell'icona in {@code fragments/icone.html}
     * @param shortLabel nome breve nella barra in basso del telefono
     * @param section titolo del gruppo nel menu laterale, vuoto per il primo gruppo
     * @param tab true se la voce compare nella barra in basso
     * @param also altri percorsi che accendono questa voce (es. le liste di destinatari dentro Comunicazioni)
     */
    public record Link(String path, String label, String icon, String shortLabel, String section, boolean tab,
                       List<String> also) {

        /**
         * Voce semplice, senza icona né sezione.
         *
         * @param path percorso
         * @param label nome
         */
        public Link(String path, String label) {
            this(path, label, "dots", label, "", false, List.of());
        }

        /**
         * Lunghezza del percorso della voce (o di uno dei suoi alias) che contiene la pagina aperta.
         *
         * @param requestPath percorso aperto
         * @return lunghezza del prefisso più lungo, -1 se la voce non contiene la pagina
         */
        int matchLength(String requestPath) {
            return Stream.concat(Stream.of(path), also.stream())
                    .filter(p -> requestPath.equals(p) || requestPath.startsWith(p + "/"))
                    .mapToInt(String::length).max().orElse(-1);
        }
    }

    /**
     * Un gruppo di voci del menu laterale.
     *
     * @param title titolo del gruppo, vuoto per il primo
     * @param links voci del gruppo
     */
    public record Section(String title, List<Link> links) { }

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

        /**
         * Voci raggruppate per sezione, nell'ordine del menu.
         *
         * @return gruppi del menu laterale
         */
        public List<Section> sections() {
            Map<String, List<Link>> grouped = new LinkedHashMap<>();
            links.forEach(l -> grouped.computeIfAbsent(l.section(), k -> new ArrayList<>()).add(l));
            return grouped.entrySet().stream().map(e -> new Section(e.getKey(), List.copyOf(e.getValue()))).toList();
        }

        /**
         * Voci della barra in basso del telefono.
         *
         * @return le voci principali dell'area
         */
        public List<Link> tabs() {
            return links.stream().filter(Link::tab).toList();
        }

        /**
         * Voci che sul telefono non stanno nella barra in basso: si raggiungono da «Altro» (#149, revisione della PR #207).
         *
         * @return le voci dell'area senza posto nella barra
         */
        public List<Link> more() {
            return links.stream().filter(l -> !l.tab()).toList();
        }

        /**
         * Dice se la pagina aperta è una delle voci di «Altro», per evidenziare «Altro» nella barra.
         *
         * @return true se la voce corrente non è nella barra in basso
         */
        public boolean currentInMore() {
            return more().stream().anyMatch(this::isCurrent);
        }

        /**
         * Contatori da mostrare nel menu: quelli calcolati dallo shell e quelli che un modulo ha messo nella pagina.
         *
         * @param shellBadges contatori di {@link ShellModelAdvice}, anche {@code null}
         * @param menuBadges contatori aggiunti da un modulo ({@code menuBadges}), anche {@code null}
         * @return contatori maggiori di zero per percorso, solo per le voci di quest'area
         */
        public Map<String, Long> badges(Map<String, Long> shellBadges, Map<String, Long> menuBadges) {
            Set<String> paths = links.stream().map(Link::path).collect(Collectors.toSet());
            return Stream.of(shellBadges, menuBadges).filter(Objects::nonNull).flatMap(m -> m.entrySet().stream())
                    .filter(e -> e.getValue() > 0 && paths.contains(e.getKey()))
                    .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue, Long::sum));
        }

        /**
         * Somma dei contatori delle voci di «Altro», mostrata sul pulsante «Altro».
         *
         * @param badges contatori per percorso, anche {@code null}
         * @return quante cose attendono nelle voci fuori dalla barra
         */
        public long moreBadgeTotal(Map<String, Long> badges) {
            return badges == null ? 0 : more().stream().mapToLong(l -> badges.getOrDefault(l.path(), 0L)).sum();
        }

        /**
         * Pagina della campanella nella testata: le notifiche degli esiti per l'OPT, le comunicazioni per l'operatore.
         *
         * @return percorso, o {@code null} se l'area non ha avvisi da mostrare (Banco, amministrazione)
         */
        public String noticesPath() {
            return links.stream().map(Link::path)
                    .filter(p -> p.equals("/opt/notifications") || p.equals("/communications"))
                    .findFirst().orElse(null);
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

    private static Link link(String path, String label, String icon, String shortLabel, String section, boolean tab,
                             String... also) {
        return new Link(path, label, icon, shortLabel, section, tab, List.of(also));
    }

    private static final Map<String, Area> AREAS = Map.of(
            "ROLE_OPERATORE_OPT", new Area("/opt", "Home", List.of(
                    link("/opt", "Home", "home", "Home", "", true),
                    link("/opt/requests/new", "Nuova richiesta", "plus", "Nuova", "", true),
                    link("/opt/requests", "Le mie richieste", "file", "Richieste", "", true),
                    link("/opt/proposals", "Proposte ricevute", "hand", "Proposte", "", true),
                    link("/opt/appointments", "Appuntamenti", "calendar", "Agenda", "", false, "/opt/assigned"),
                    link("/opt/history", "Storico", "clock", "Storico", "", false),
                    link("/opt/profile", "La mia anagrafica", "info", "Anagrafica", "La mia organizzazione", false),
                    link("/opt/measures", "Misure e capacità", "apple", "Misure", "La mia organizzazione", false),
                    link("/opt/reporting/section-one", "Dati quantitativi", "scale", "Dati", "La mia organizzazione", false),
                    link("/opt/notifications", "Notifiche", "bell", "Notifiche", "Avvisi", false),
                    link("/communications", "Comunicazioni", "chat", "Avvisi", "Avvisi", true)), null),
            "ROLE_OPERATORE_BANCO", new Area("/banco", "Scrivania", List.of(
                    link("/banco", "Scrivania", "home", "Scrivania", "", true),
                    link("/banco/requests", "Coda richieste", "queue", "Coda", "", true),
                    link("/banco/appointments", "Appuntamenti da fissare", "calendar", "Da fissare", "", false),
                    link("/banco/history", "Storico", "clock", "Storico", "", false),
                    link("/banco/activity", "Registro attività", "activity", "Attività", "", false),
                    link("/banco/offered-measures", "Offerta delle OPT", "map", "Mappa", "Rete", true),
                    link("/banco/organizations/proposals", "Modifiche anagrafiche", "check", "Anagrafiche", "Rete", false),
                    link("/banco/operators", "Operatori", "briefcase", "Operatori", "Rete", false),
                    link("/banco/catalog", "Catalogo misure", "book", "Catalogo", "Rete", false),
                    link("/banco/reporting/sheets", "Schede operatori", "file", "Schede", "Rendicontazione", true),
                    link("/banco/reporting/section-one", "Dati quantitativi OPT", "scale", "Dati", "Rendicontazione", false),
                    link("/banco/reporting/summary", "Riepilogo per il portale", "arrowDown", "Riepilogo", "Rendicontazione", false),
                    link("/banco/communications", "Comunicazioni", "send", "Invia", "Comunicazioni", true,
                            "/banco/recipient-groups")), null),
            "ROLE_OPERATORE_PAGATO_DAL_BANCO", new Area("/operatore", "La mia area", List.of(
                    link("/operatore", "La mia area", "home", "Home", "", true),
                    link("/operatore/proposals", "Proposte ricevute", "hand", "Proposte", "", true),
                    link("/operatore/appointments", "Appuntamenti", "calendar", "Agenda", "", true, "/operatore/assigned"),
                    link("/operatore/history", "Storico", "clock", "Storico", "", false),
                    link("/operatore/notifications", "Notifiche", "bell", "Notifiche", "Avvisi", false),
                    link("/operatore/reporting/sheet", "Scheda trimestrale", "file", "Scheda", "Rendicontazione", true),
                    link("/communications", "Comunicazioni", "chat", "Avvisi", "Avvisi", true)), null),
            "ROLE_AMMINISTRATORE_ACCOUNT", new Area("/admin", "Account e accessi", List.of(
                    link("/admin", "Account e accessi", "users", "Account", "", true),
                    link("/admin/accounts/new-opt", "Nuovo account OPT", "heart", "OPT", "Nuovo account", true),
                    link("/admin/accounts/new-operator", "Nuovo account operatore", "briefcase", "Operatore", "Nuovo account", true),
                    link("/admin/accounts/import", "Importa da CSV", "arrowUp", "Importa", "Nuovo account", true),
                    link("/admin/activity", "Registro attività", "activity", "Attività", "Controllo", true),
                    link("/admin/organizations/proposals", "Modifiche anagrafiche", "check", "Anagrafiche", "Controllo", false)), null));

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

    private Area areaFor(Authentication authentication) {
        Area base = areaOf(authentication);
        if (base == null || !demoSmtpEnabled || !"/admin".equals(base.path())) {
            return base;
        }
        List<Link> extended = new ArrayList<>(base.links());
        extended.add(link("/demo/mail", "Casella SMTP demo", "chat", "Mail demo", "Demo", false));
        return new Area(base.path(), base.label(), List.copyOf(extended), base.currentPath());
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
        Area area = principal instanceof Authentication authentication ? areaFor(authentication) : null;
        if (area == null) {
            return null;
        }
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String current = area.links().stream().filter(l -> l.matchLength(path) >= 0)
                .max(Comparator.comparingInt(l -> l.matchLength(path))).map(Link::path).orElse(null);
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
        Area area = principal instanceof Authentication authentication ? areaFor(authentication) : null;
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
                "/banco/appointments", work.appointmentsToSchedule(),
                "/operatore/notifications", work.unseenAppointments(),
                "/opt/proposals", work.pendingProposals(),
                "/operatore/proposals", work.pendingProposals(),
                "/opt/notifications", work.unseenOutcomes() + work.unseenAppointments(),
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