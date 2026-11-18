package picus.providers.infrastructure;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.providers.domain.Provider;
import picus.providers.domain.ProviderKind;
import picus.providers.domain.ProviderRepository;

/**
 * Dati fittizi per la demo MVP: caricamento idempotente, nessun profilo Spring. Gira dopo il catalogo e gli
 * account ({@code @Order}).
 *
 * <p>Il collegamento all'account che risponde segue la demo: le OPT erogatrici sono «OPT Alpha» e «OPT Beta»
 * (gli identificativi coincidono con {@code DemoOrganizationsInitializer}); le loro misure sono le dichiarazioni
 * US-05 e la griglia resta vuota. L'Operatore pagato dal Banco è
 * l'utente {@code operatore-pagato-dal-banco}, il cui identificativo è generato all'avvio e si legge impersonando
 * l'account come fanno gli altri seed.
 */
@Component
@Order(2)
@RequiredArgsConstructor
class DemoProvidersInitializer implements ApplicationRunner {
    static final UUID CENTRO_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    static final UUID OPT_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    static final UUID OPERATOR_ID = UUID.fromString("77777777-7777-7777-7777-777777777777");
    private static final UUID OPT_ALPHA_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OPT_BETA_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID OPT_ALPHA_PROVIDER_ID = UUID.fromString("66666666-6666-6666-6666-666666666666");
    private static final String OPERATOR_USERNAME = "operatore-pagato-dal-banco";
    private final ProviderRepository providers;
    private final CatalogQueryService catalog;
    private final IdentityQueryService identity;

    @Override
    public void run(ApplicationArguments args) {
        // Tre comuni: "Comune demo" e "Comune confinante" sono adiacenti in picus.municipality-adjacencies (US-08a).
        createIfMissing(CENTRO_ID, "Centro PICUS", ProviderKind.CENTRO_PICUS, "Altro comune",
            List.of("Sostegno psicologico", "Altro da definire"), null, null);
        // Le OPT erogatrici sono candidate per le misure che dichiarano (US-05): la griglia resta vuota.
        createIfMissing(OPT_ALPHA_PROVIDER_ID, "OPT Alpha", ProviderKind.OPT_EROGATRICE, "Comune demo",
            List.of(), OPT_ALPHA_ID, null);
        createIfMissing(OPT_ID, "OPT Beta", ProviderKind.OPT_EROGATRICE, "Comune demo",
            List.of(), OPT_BETA_ID, null);
        createIfMissing(OPERATOR_ID, "Operatore demo del Banco", ProviderKind.OPERATORE_PAGATO_DAL_BANCO,
            "Comune confinante",
            List.of("Sostegno psicologico", "Orientamento alla ricerca di lavoro", "Altro da definire"),
            null, operatorAccountId());
    }

    private void createIfMissing(UUID id, String name, ProviderKind kind, String municipality,
                                 List<String> offeredMeasureNames, UUID organizationId, UUID accountUserId) {
        if (!providers.existsById(id)) {
            // Offerte decise il 15/11 (US-07): alcune misure restano senza candidati di proposito, per la demo.
            Set<UUID> offered = catalog.activeMeasures().stream()
                .filter(m -> offeredMeasureNames.contains(m.name()))
                .map(MeasureView::id)
                .collect(Collectors.toSet());
            providers.save(new Provider(id, name, kind, municipality, offered, organizationId, accountUserId));
        }
    }

    /**
     * Identificativo dell'Operatore pagato dal Banco, letto impersonando il suo account come fanno gli altri seed.
     * Con l'identità simulata nei test di persistenza non c'è un utente: il collegamento resta vuoto.
     */
    private UUID operatorAccountId() {
        SecurityContext previous = SecurityContextHolder.getContext();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(OPERATOR_USERNAME, null, List.of()));
        SecurityContextHolder.setContext(context);
        try {
            CurrentUser user = identity.currentUser();
            return user == null ? null : user.userId();
        } finally {
            SecurityContextHolder.setContext(previous);
        }
    }
}
