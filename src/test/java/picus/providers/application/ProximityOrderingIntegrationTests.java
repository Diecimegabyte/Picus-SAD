package picus.providers.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.providers.api.ProviderQueryService;
import picus.providers.domain.Provider;
import picus.providers.domain.ProviderKind;
import picus.providers.domain.ProviderRepository;

/** Verifica che la prossimità usi davvero i confini ISTAT caricati da geo/ (US-08a). */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:proximity", "picus.demo.offered-measures=true"})
class ProximityOrderingIntegrationTests {
    // OPT Alpha della demo, a Napoli (vedi DemoOrganizationsInitializer): richiedente, quindi esclusa dai candidati.
    private static final UUID OPT_ALPHA_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired ProviderQueryService providers;
    @Autowired CatalogQueryService catalog;
    @Autowired ProviderRepository providerRepository;

    @Test
    void candidatesAreOrderedBySameMunicipalityAdjacentAndOthers() {
        UUID measureId = catalog.activeMeasures().stream()
            .filter(m -> m.name().equals("Altro da definire"))
            .map(MeasureView::id)
            .findFirst()
            .orElseThrow();
        // Un Centro a Napoli rende visibile il primo livello. L'Operatore demo, a Casoria, copre anche Napoli (US-06).
        providerRepository.save(new Provider(UUID.randomUUID(), "Centro di prova a Napoli", ProviderKind.CENTRO_PICUS,
            "Napoli", Set.of(measureId)));

        List<String> municipalities = providers.findProvidersOffering(measureId, OPT_ALPHA_ID).stream()
            .map(p -> p.municipality())
            .toList();

        // Stesso comune o comune coperto (Napoli, Casoria), confinante (Pozzuoli), altro (Salerno).
        assertThat(municipalities).containsExactly("Casoria", "Napoli", "Pozzuoli", "Salerno");
        // L'OPT Alpha è la richiedente e non compare; OPT Beta è confinante, Centro PICUS è lontano.
        assertThat(providers.findProvidersOffering(measureId, OPT_ALPHA_ID)).extracting(p -> p.displayName())
            .containsExactly("Operatore demo del Banco", "Centro di prova a Napoli", "OPT Beta", "Centro PICUS");
    }
}
