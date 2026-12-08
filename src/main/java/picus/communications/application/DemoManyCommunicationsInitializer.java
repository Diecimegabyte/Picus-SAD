package picus.communications.application;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.domain.AudienceType;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.CommunicationRecipient;
import picus.communications.domain.CommunicationRecipientRepository;
import picus.communications.domain.ContentFormat;
import picus.communications.domain.RecipientGroup;
import picus.communications.domain.RecipientGroupRepository;
import picus.identity.api.IdentityQueryService;

/**
 * Comunicazioni demo del Banco con aperture e conferme di lettura, per vedere elenchi, statistiche e ricevute (#149).
 *
 * <p>Solo per la demo locale ({@code picus.demo.many-communications}, spento nei test). L'invio passa dal caso d'uso
 * vero (destinatari risolti, testo formattato pulito, controllo del codice fiscale). Le letture degli account demo
 * passano dall'area comunicazioni; per le altre OPT demo, che non hanno un utente, si registra l'apertura senza account.
 */
@Slf4j
@Component
@Profile("demo")
@ConditionalOnProperty(name = "picus.demo.many-communications", havingValue = "true", matchIfMissing = false)
@Order(5)
@RequiredArgsConstructor
class DemoManyCommunicationsInitializer implements ApplicationRunner {

    private static final String BANCO = "operatore-banco";
    private static final List<String> READERS = List.of("operatore-opt", "operatore-opt-2", "operatore-pagato-dal-banco");

    /** Un invio demo: oggetto, testo, scelta dei destinatari, lista (per nome) e quota di letture. */
    private record Invio(String title, String content, ContentFormat format, AudienceType audience, String group,
                         CommunicationCategory category, int openedPercent, int confirmedPercent) { }

    private static final List<Invio> INVII = List.of(
            new Invio("Benvenuti in PICUS",
                    "<p>Da oggi le <strong>richieste di aiuto</strong> si inviano al Banco da PICUS.</p>"
                            + "<ul><li>Descrivete il bisogno, mai la persona.</li><li>Seguite lo stato dalla vostra area.</li></ul>"
                            + "<p class=\"c-oliva\">Grazie per far parte della rete.</p>",
                    ContentFormat.HTML, AudienceType.TUTTE_LE_OPT, null, CommunicationCategory.INSTITUTIONAL, 90, 75),
            new Invio("Nuove misure nel catalogo",
                    "Nel catalogo sono state aggiunte misure di sostegno scolastico e di orientamento al lavoro.\n\n"
                            + "Se la vostra organizzazione può offrirle, dichiaratele dalla pagina delle misure offerte.",
                    ContentFormat.PLAIN, AudienceType.TUTTE_LE_OPT, null, CommunicationCategory.INSTITUTIONAL, 70, 40),
            new Invio("Allerta meteo per il fine settimana",
                    "<p><strong class=\"c-rosso\">Allerta arancione</strong> sulla fascia costiera da sabato mattina.</p>"
                            + "<p>Verificate i contatti dei volontari e <em>segnalate subito</em> le persone fragili che seguite.</p>",
                    ContentFormat.HTML, AudienceType.GRUPPO, "Protezioni Civili", CommunicationCategory.INSTITUTIONAL, 100, 80),
            new Invio("Raccolta alimentare di dicembre",
                    "<h3>Raccolta di dicembre</h3><p>Le parrocchie che partecipano possono ritirare i pacchi "
                            + "<span class=\"evidenziato\">dal 15 al 20 dicembre</span> presso il magazzino del Banco.</p>",
                    ContentFormat.HTML, AudienceType.GRUPPO, "Parrocchie", CommunicationCategory.INSTITUTIONAL, 60, 30),
            new Invio("Incontro con le amministrazioni comunali",
                    "Giovedì alle 10 si terrà un incontro online sul coordinamento dei servizi sociali.\n\n"
                            + "Il link arriverà il giorno prima.",
                    ContentFormat.PLAIN, AudienceType.GRUPPO, "Comuni", CommunicationCategory.INSTITUTIONAL, 50, 20),
            new Invio("Promemoria: scheda trimestrale",
                    "Ricordiamo di compilare e inviare la scheda del trimestre appena concluso entro la fine del mese.",
                    ContentFormat.PLAIN, AudienceType.TUTTI_GLI_OPERATORI, null, CommunicationCategory.QUARTERLY_REPORT_REMINDER, 100, 50),
            new Invio("Formazione per gli operatori interni",
                    "<p>Corso di aggiornamento sull'<strong>ascolto attivo</strong>: tre incontri a gennaio.</p>",
                    ContentFormat.HTML, AudienceType.GRUPPO, "Operatori interni", CommunicationCategory.INSTITUTIONAL, 100, 100),
            new Invio("Aggiornamento delle regole sulla privacy",
                    "<p>Nelle note delle richieste <strong>non vanno mai</strong> nomi, indirizzi o codici fiscali.</p>"
                            + "<ol><li>Descrivete il bisogno.</li><li>Indicate solo se è un singolo o un nucleo.</li></ol>",
                    ContentFormat.HTML, AudienceType.TUTTE_LE_OPT, null, CommunicationCategory.INSTITUTIONAL, 40, 15),
            new Invio("Napoli e Pozzuoli: nuovo punto di ascolto",
                    "Da lunedì è attivo un nuovo punto di ascolto a Pozzuoli, aperto il martedì e il giovedì pomeriggio.",
                    ContentFormat.PLAIN, AudienceType.GRUPPO, "Napoli e Pozzuoli", CommunicationCategory.INSTITUTIONAL, 0, 0));

    private final CommunicationService communications;
    private final CommunicationInboxService inbox;
    private final CommunicationRecipientRepository recipients;
    private final RecipientGroupRepository groups;
    private final IdentityQueryService identity;
    private final Clock clock;

    @Override
    @Transactional // le letture registrate senza account sono aggiornamenti diretti: serve una transazione
    public void run(ApplicationArguments args) {
        if (!callAs(BANCO, communications::listAllForBanco).isEmpty()) {
            return;
        }
        UUID author = callAs(BANCO, () -> identity.currentUser().userId());
        List<RecipientGroup> lists = groups.findAll();
        for (Invio invio : INVII) {
            try {
                UUID groupId = invio.group() == null ? null : lists.stream()
                        .filter(g -> g.getName().equals(invio.group())).findFirst().map(RecipientGroup::getId).orElseThrow();
                UUID id = callAs(BANCO, () -> communications.createCommunication(new CreateCommunicationCommand(
                        invio.title(), invio.content(), invio.audience(), groupId, Set.of(), invio.category(), author,
                        List.of(), null, Set.of(), invio.format()), false));
                read(id, invio);
            } catch (RuntimeException e) {
                // Una comunicazione demo che non si può inviare non deve fermare l'avvio.
                log.warn("Comunicazione demo «{}» non inviata: {}", invio.title(), e.getMessage());
            }
        }
    }

    /** Apre e conferma una quota dei destinatari, in modo ripetibile (ordine per nome). */
    private void read(UUID communicationId, Invio invio) {
        // Prima gli account demo, dalla loro area: chi apre e chi conferma risulta con il proprio account.
        for (int i = 0; i < READERS.size(); i++) {
            boolean opens = invio.openedPercent() > 0;
            boolean confirms = invio.confirmedPercent() >= 50 || (invio.confirmedPercent() > 0 && i == 0);
            if (opens) {
                callAs(READERS.get(i), () -> confirms ? inbox.confirm(communicationId).isPresent() : inbox.open(communicationId));
            }
        }
        List<CommunicationRecipient> rows = recipients.findByCommunicationIdOrderByDisplayNameAsc(communicationId);
        Instant now = Instant.now(clock);
        for (int i = 0; i < rows.size(); i++) {
            CommunicationRecipient row = rows.get(i);
            if (row.getOpenedAt() != null) {
                continue;
            }
            int slot = (i * 37) % 100;
            if (slot < invio.openedPercent()) {
                recipients.markOpened(row.getId(), now, null);
            }
            if (slot < invio.confirmedPercent()) {
                recipients.markConfirmed(row.getId(), now, null);
            }
        }
    }

    private static <T> T callAs(String username, Supplier<T> action) {
        SecurityContext previous = SecurityContextHolder.getContext();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(username, null, List.of()));
        SecurityContextHolder.setContext(context);
        try {
            return action.get();
        } finally {
            SecurityContextHolder.setContext(previous);
        }
    }
}