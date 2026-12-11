package picus.requests.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.providers.api.ProviderQueryService;
import picus.providers.api.ProviderType;
import picus.providers.api.ProviderView;
import picus.requests.domain.AppointmentNotHeldReason;
import picus.requests.domain.AppointmentOutcome;
import picus.requests.domain.AppointmentOutcomeDetails;
import picus.requests.domain.RecipientType;
import picus.requests.domain.RequestStatus;
import picus.requests.domain.ServiceRequestRepository;

/**
 * Molte richieste demo, in tutti gli stati, per vedere coda, storico, notifiche e scrivanie piene (#149).
 *
 * <p>Solo per la demo locale ({@code picus.demo.many-requests}, spento nei test). Passa dai casi d'uso veri, con
 * l'identità di chi agisce, quindi rispetta coda equa, candidature e notifiche. Le note descrivono il bisogno e mai
 * la persona (QS-03). Gira dopo {@link DemoRequestsInitializer} e solo se le richieste sono ancora quelle del seed base.
 */
@Component
@Profile("demo")
@ConditionalOnProperty(name = "picus.demo.many-requests", havingValue = "true", matchIfMissing = false)
@Order(4)
@RequiredArgsConstructor
class DemoManyRequestsInitializer implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DemoManyRequestsInitializer.class);
    private static final String BANCO = "operatore-banco";
    private static final String OPT_ALPHA = "operatore-opt";
    private static final String OPT_BETA = "operatore-opt-2";
    private static final String OPERATORE = "operatore-pagato-dal-banco";
    private static final UUID OPT_ALPHA_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OPT_BETA_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    /** Esito da ottenere per ogni richiesta. */
    private enum Esito { ACCETTATA, RIFIUTATA_DAL_BANCO, RIFIUTATA_DAL_CANDIDATO_POI_ACCETTATA, PROPOSTA_APERTA, IN_LAVORAZIONE, IN_CODA }

    private static final List<String> NOTE = List.of(
            "Nucleo con tre minori, servono pasti equilibrati con il pacco alimentare",
            "Persona anziana sola, chiede compagnia e ascolto due volte a settimana",
            "Ragazzo delle medie in difficoltà con matematica e italiano",
            "Adulto senza lavoro da un anno, cerca aiuto per il curriculum",
            "Famiglia con difficoltà a gestire le spese del mese",
            "Persona con disabilità, deve essere accompagnata agli uffici del Comune",
            "Donna con due figli piccoli, chiede orientamento ai servizi del territorio",
            "Studente straniero, serve aiuto con la lingua italiana per la scuola",
            "Coppia anziana, chiede informazioni su bonus e agevolazioni",
            "Persona senza dimora, chiede accompagnamento ai servizi sanitari",
            "Genitore solo, chiede supporto per l'organizzazione familiare",
            "Giovane adulto, chiede un colloquio di sostegno dopo un lutto");

    private final RequestService requests;
    private final ServiceRequestRepository repository;
    private final DemoRequestHistory history;
    private final CatalogQueryService catalog;
    private final ProviderQueryService providers;

    @Override
    public void run(ApplicationArguments args) {
        if (repository.findAllForBanco().size() > 4) {
            return;
        }
        // Le Inviate del seed base passano in lavorazione: ogni presa in carico qui sotto deve essere la più vecchia.
        // L'elenco del Banco è già in ordine di arrivo (FIFO), lo stesso che la presa in carico pretende.
        repository.findAllForBanco().stream().filter(r -> r.getStatus() == RequestStatus.INVIATA)
                .forEach(r -> callAs(BANCO, () -> {
                    requests.takeCharge(r.getId());
                    return null;
                }));
        List<MeasureView> measures = catalog.activeMeasures();
        Esito[] plan = {
                Esito.ACCETTATA, Esito.ACCETTATA, Esito.RIFIUTATA_DAL_BANCO, Esito.ACCETTATA, Esito.PROPOSTA_APERTA,
                Esito.RIFIUTATA_DAL_CANDIDATO_POI_ACCETTATA, Esito.ACCETTATA, Esito.IN_LAVORAZIONE, Esito.ACCETTATA,
                Esito.RIFIUTATA_DAL_BANCO, Esito.ACCETTATA, Esito.PROPOSTA_APERTA, Esito.ACCETTATA, Esito.ACCETTATA,
                Esito.RIFIUTATA_DAL_CANDIDATO_POI_ACCETTATA, Esito.PROPOSTA_APERTA, Esito.ACCETTATA, Esito.RIFIUTATA_DAL_BANCO,
                Esito.ACCETTATA, Esito.IN_LAVORAZIONE, Esito.ACCETTATA, Esito.PROPOSTA_APERTA, Esito.ACCETTATA,
                Esito.RIFIUTATA_DAL_BANCO, Esito.ACCETTATA, Esito.ACCETTATA, Esito.PROPOSTA_APERTA, Esito.ACCETTATA,
                Esito.IN_CODA, Esito.IN_CODA, Esito.IN_CODA, Esito.IN_CODA, Esito.IN_CODA, Esito.IN_CODA };
        RecipientType[] recipients = RecipientType.values();
        for (int i = 0; i < plan.length; i++) {
            try {
                seed(i, plan[i], measures, recipients);
            } catch (RuntimeException e) {
                // Una richiesta demo che non si può portare nello stato voluto non deve fermare l'avvio.
                LOG.warn("Richiesta demo {} non completata: {}", i, e.getMessage());
            }
        }
    }

    private void seed(int i, Esito esito, List<MeasureView> measures, RecipientType[] recipients) {
        MeasureView measure = measures.get((i * 7 + 3) % measures.size());
        boolean alpha = i % 3 != 2;
        String requester = alpha ? OPT_ALPHA : OPT_BETA;
        UUID requesterOrg = alpha ? OPT_ALPHA_ID : OPT_BETA_ID;
        RecipientType recipient = recipients[i % recipients.length];
        String note = NOTE.get(i % NOTE.size());
        UUID id = callAs(requester, () -> requests.submitRequest(new SubmitRequestCommand(measure.id(), recipient, note)));
        if (esito == Esito.IN_CODA) {
            return;
        }
        // È l'unica Inviata in coda (le «in coda» arrivano tutte alla fine): la presa in carico rispetta l'ordine.
        callAs(BANCO, () -> {
            requests.takeCharge(id);
            return null;
        });
        // Solo candidati di cui la demo sa chi risponde: le altre OPT demo non hanno un utente noto qui.
        List<ProviderView> candidates = providers.findProvidersOffering(measure.id(), requesterOrg).stream()
                .filter(provider -> accountOf(provider).isPresent() || bancoRecords(provider)).toList();
        if (esito == Esito.IN_LAVORAZIONE) {
            return;
        }
        if (esito == Esito.RIFIUTATA_DAL_BANCO || candidates.isEmpty()) {
            callAs(BANCO, () -> {
                requests.rejectRequest(id, candidates.isEmpty()
                        ? "Al momento nessun erogatore offre questa misura nella zona: si può inviare di nuovo più avanti."
                        : "Il bisogno è già seguito da un altro servizio del territorio.");
                return null;
            });
            return;
        }
        ProviderView first = candidates.get(i % candidates.size());
        UUID proposal = callAs(BANCO, () -> requests.proposeToProvider(id, first.id(), false));
        if (esito == Esito.PROPOSTA_APERTA) {
            return;
        }
        if (esito == Esito.RIFIUTATA_DAL_CANDIDATO_POI_ACCETTATA && candidates.size() > 1) {
            answer(id, proposal, first, false);
            ProviderView second = candidates.get((i + 1) % candidates.size());
            UUID next = callAs(BANCO, () -> requests.proposeToProvider(id, second.id(), false));
            answer(id, next, second, true);
        } else {
            answer(id, proposal, first, true);
        }
    }

    /** Risponde chi ha l'account dell'erogatore; per un erogatore senza account registra la risposta il Banco. */
    private void answer(UUID requestId, UUID proposalId, ProviderView provider, boolean accept) {
        Optional<String> account = accountOf(provider);
        // Appuntamenti vari (US-36): futuri in presenza e a distanza, passati, e qualche pratica ancora da fissare.
        int slot = answered++;
        DemoAppointments.Demo appointment = DemoAppointments.forIndex(slot);
        String actor = account.orElse(BANCO);
        callAs(actor, () -> {
            if (accept) {
                history.accept(requestId, proposalId, appointment.details(), appointment.now());
                if (appointment.details() != null && !appointment.details().startsAt().isAfter(java.time.Instant.now())) {
                    if (slot == 3) {
                        history.recordOutcome(requestId,
                            new AppointmentOutcomeDetails(AppointmentOutcome.SVOLTO, null, null),
                            java.time.Instant.now());
                    } else if (slot == 7) {
                        history.recordOutcome(requestId,
                            new AppointmentOutcomeDetails(AppointmentOutcome.NON_SVOLTO,
                                AppointmentNotHeldReason.PERSONA_NON_PRESENTATA, null),
                            java.time.Instant.now());
                    }
                }
            } else if (account.isPresent()) {
                requests.refuseAsCandidate(requestId, proposalId);
            } else {
                requests.recordProviderRefusal(requestId, proposalId);
            }
            return null;
        });
    }

    /** Risposte date finora: sceglie il tipo di appuntamento demo. */
    private int answered;

    private static Optional<String> accountOf(ProviderView provider) {
        if (OPT_BETA_ID.equals(provider.organizationId())) {
            return Optional.of(OPT_BETA);
        }
        if (OPT_ALPHA_ID.equals(provider.organizationId())) {
            return Optional.of(OPT_ALPHA);
        }
        if (provider.type() == ProviderType.OPERATORE_PAGATO_DAL_BANCO && provider.accountUserId() != null) {
            return Optional.of(OPERATORE);
        }
        return Optional.empty();
    }

    /** Erogatore senza organizzazione né account: la sua risposta la registra il Banco. */
    private static boolean bancoRecords(ProviderView provider) {
        return provider.organizationId() == null && provider.accountUserId() == null;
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