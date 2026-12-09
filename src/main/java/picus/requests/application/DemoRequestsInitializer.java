package picus.requests.application;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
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
import picus.requests.domain.RecipientType;
import picus.requests.domain.ServiceRequestRepository;

/**
 * Crea all'avvio quattro richieste demo, una per stato finale, passando dai casi d'uso reali.
 *
 * <p>Solo per la demo locale. Gira dopo utenti, organizzazioni, misure ed erogatori ({@code @Order}).
 * Il contesto di sicurezza impersona l'Operatore OPT e poi il Banco: i casi d'uso leggono da lì chi agisce.
 */
@Component
@Profile("demo")
@ConditionalOnProperty(name = "picus.demo.requests", havingValue = "true", matchIfMissing = true)
@Order(3)
@RequiredArgsConstructor
class DemoRequestsInitializer implements ApplicationRunner {
    private static final String OPT_USERNAME = "operatore-opt";
    private static final String BANCO_USERNAME = "operatore-banco";
    private static final String OPT_BETA_USERNAME = "operatore-opt-2";
    /** OPT Alpha richiedente: non può essere candidata per le proprie richieste (vedi DemoOrganizationsInitializer). */
    private static final UUID OPT_ALPHA_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OPT_BETA_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private final RequestService requests;
    private final AppointmentService appointments;
    private final ServiceRequestRepository repository;
    private final CatalogQueryService catalog;
    private final ProviderQueryService providers;

    @Override
    public void run(ApplicationArguments args) {
        if (!repository.findAllForBanco().isEmpty()) {
            return;
        }
        // Gli UUID delle misure sono casuali: si cerca per nome. Ogni misura usata ha un erogatore demo.
        UUID alimentare = measureId("Educativa alimentare");
        UUID psicologico = measureId("Sostegno psicologico");
        UUID lavoro = measureId("Orientamento alla ricerca di lavoro");
        UUID scolastico = measureId("Sostegno scolastico");

        // Una richiesta alla volta: ogni presa in carico è l'unica Inviata in coda, quindi la più vecchia.
        UUID accettata = submit(alimentare, RecipientType.NUCLEO,
                "Nucleo con due minori, richiesta di supporto alimentare per tre mesi");
        runAsBanco(() -> requests.takeCharge(accettata));
        UUID proposta = callAsBanco(() -> requests.proposeToProvider(accettata, candidate(alimentare), false));
        // L'OPT erogatrice accetta dal proprio account; poi il Banco fissa l'appuntamento (US-42): fra tre giorni
        // alle 10, nella sede dell'OPT Beta.
        callAs(OPT_BETA_USERNAME, () -> {
            requests.acceptAsCandidate(accettata, proposta);
            return null;
        });
        runAsBanco(() -> appointments.scheduleForBanco(accettata, DemoAppointments.inPerson(3, 10)));

        UUID rifiutata = submit(lavoro, RecipientType.SINGOLO,
                "Adulto disoccupato da un anno, richiesta di orientamento al lavoro");
        runAsBanco(() -> requests.takeCharge(rifiutata));
        runAsBanco(() -> requests.rejectRequest(rifiutata, "Bisogno già seguito da un altro servizio del territorio"));

        UUID inLavorazione = submit(psicologico, RecipientType.SINGOLO,
                "Persona sola over 65, richiesta di colloqui di sostegno psicologico");
        runAsBanco(() -> requests.takeCharge(inLavorazione));
        // Proposta aperta all'Operatore pagato dal Banco: la risposta si dà da /operatore/proposals.
        callAsBanco(() -> requests.proposeToProvider(inLavorazione, operatorCandidate(psicologico), false));

        submit(scolastico, RecipientType.SINGOLO,
                "Studente delle superiori, richiesta di sostegno scolastico nel pomeriggio");
    }

    private UUID measureId(String name) {
        return catalog.activeMeasures().stream().filter(measure -> measure.name().equals(name))
                .findFirst().map(MeasureView::id).orElseThrow(() -> new IllegalStateException("Misura demo assente: " + name));
    }

    /**
     * L'OPT Beta tra i candidati della misura: risponde poi dal suo account. Si cerca per organizzazione e non si
     * prende il primo, perché l'ordine per vicinanza dipende da quante OPT demo ci sono nel comune di Alpha.
     */
    private UUID candidate(UUID measureId) {
        return providers.findProvidersOffering(measureId, OPT_ALPHA_ID).stream()
                .filter(provider -> OPT_BETA_ID.equals(provider.organizationId()))
                .findFirst().orElseThrow(() -> new IllegalStateException("OPT Beta demo non candidata per la misura"))
                .id();
    }

    /** Operatore pagato dal Banco che offre la misura, per la demo della risposta dall'area operatore. */
    private UUID operatorCandidate(UUID measureId) {
        return providers.findProvidersOffering(measureId).stream()
                .filter(provider -> provider.type() == ProviderType.OPERATORE_PAGATO_DAL_BANCO)
                .findFirst().orElseThrow(() -> new IllegalStateException("Operatore demo assente"))
                .id();
    }

    private UUID submit(UUID measureId, RecipientType recipientType, String note) {
        return callAs(OPT_USERNAME, () -> requests.submitRequest(new SubmitRequestCommand(measureId, recipientType, note)));
    }

    private void runAsBanco(Runnable action) {
        callAsBanco(() -> {
            action.run();
            return null;
        });
    }

    private <T> T callAsBanco(Supplier<T> action) {
        return callAs(BANCO_USERNAME, action);
    }

    /** Il ruolo lo verificano i casi d'uso sull'account nel database; qui serve solo chi agisce. */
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