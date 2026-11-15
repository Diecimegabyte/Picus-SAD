package picus.providers.infrastructure;

import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import picus.providers.domain.Provider;
import picus.providers.domain.ProviderKind;
import picus.providers.domain.ProviderRepository;

/** Dati fittizi per la demo MVP: caricamento idempotente, nessun profilo Spring. */
@Component
@RequiredArgsConstructor
class DemoProvidersInitializer implements ApplicationRunner {
    static final UUID DEMO_MEASURE_ID = UUID.fromString("33333333-3333-3333-3333-333333333333"); // deve coincidere con picus.requests.application.DemoRequestReferences.MEASURE_ID
    static final UUID CENTRO_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    static final UUID OPT_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    static final UUID OPERATOR_ID = UUID.fromString("77777777-7777-7777-7777-777777777777");
    private final ProviderRepository providers;

    @Override
    public void run(ApplicationArguments args) {
        createIfMissing(CENTRO_ID, "Centro PICUS", ProviderKind.CENTRO_PICUS, "Comune demo");
        createIfMissing(OPT_ID, "OPT erogatrice demo", ProviderKind.OPT_EROGATRICE, "Comune demo");
        createIfMissing(OPERATOR_ID, "Operatore demo del Banco", ProviderKind.OPERATORE_PAGATO_DAL_BANCO, "Comune demo");
    }

    private void createIfMissing(UUID id, String name, ProviderKind kind, String municipality) {
        if (!providers.existsById(id)) {
            providers.save(new Provider(id, name, kind, municipality, Set.of(DEMO_MEASURE_ID)));
        }
    }
}
