package picus.providers.infrastructure;

import java.util.Set;
import java.util.UUID;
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
        createIfMissing(CENTRO_ID, "Centro PICUS", ProviderKind.CENTRO_PICUS, "Comune demo");
        createIfMissing(OPT_ID, "OPT erogatrice demo", ProviderKind.OPT_EROGATRICE, "Comune demo");
        createIfMissing(OPERATOR_ID, "Operatore demo del Banco", ProviderKind.OPERATORE_PAGATO_DAL_BANCO, "Comune demo");
    }

    private void createIfMissing(UUID id, String name, ProviderKind kind, String municipality) {
        if (!providers.existsById(id)) {
            // Ogni erogatore demo offre tutte le misure attive, così il Banco trova candidati.
            providers.save(new Provider(id, name, kind, municipality,
                Set.copyOf(catalog.activeMeasures().stream().map(MeasureView::id).toList())));
        }
    }
}
