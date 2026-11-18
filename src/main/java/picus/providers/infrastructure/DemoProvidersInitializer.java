package picus.providers.infrastructure;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.providers.domain.Provider;
import picus.providers.domain.ProviderKind;
import picus.providers.domain.ProviderRepository;

/** Dati fittizi per la demo MVP: caricamento idempotente, nessun profilo Spring. Gira dopo il catalogo (@Order). */
@Component
@Order(2)
@RequiredArgsConstructor
class DemoProvidersInitializer implements ApplicationRunner {
    static final UUID CENTRO_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    static final UUID OPT_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    static final UUID OPERATOR_ID = UUID.fromString("77777777-7777-7777-7777-777777777777");
    private final ProviderRepository providers;
    private final CatalogQueryService catalog;

    @Override
    public void run(ApplicationArguments args) {
        // Tre comuni: "Comune demo" e "Comune confinante" sono adiacenti in picus.municipality-adjacencies (US-08a).
        createIfMissing(CENTRO_ID, "Centro PICUS", ProviderKind.CENTRO_PICUS, "Altro comune",
            List.of("Sostegno psicologico", "Altro da definire"));
        createIfMissing(OPT_ID, "OPT erogatrice demo", ProviderKind.OPT_EROGATRICE, "Comune demo",
            List.of("Accoglienza e ascolto", "Educativa alimentare", "Altro da definire"));
        createIfMissing(OPERATOR_ID, "Operatore demo del Banco", ProviderKind.OPERATORE_PAGATO_DAL_BANCO,
            "Comune confinante",
            List.of("Sostegno psicologico", "Orientamento alla ricerca di lavoro", "Altro da definire"));
    }

    private void createIfMissing(UUID id, String name, ProviderKind kind, String municipality,
                                 List<String> offeredMeasureNames) {
        if (!providers.existsById(id)) {
            // Offerte decise il 15/11 (US-07): alcune misure restano senza candidati di proposito, per la demo.
            Set<UUID> offered = catalog.activeMeasures().stream()
                .filter(m -> offeredMeasureNames.contains(m.name()))
                .map(MeasureView::id)
                .collect(Collectors.toSet());
            providers.save(new Provider(id, name, kind, municipality, offered));
        }
    }
}
