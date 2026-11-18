package picus.providers.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.providers.api.ProviderQueryService;

/** Verifica che la prossimità usi davvero la configurazione application.yml (US-08a). */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:proximity", "picus.demo.offered-measures=true"})
class ProximityOrderingIntegrationTests {
    // OPT Alpha della demo, nel "Comune demo" (vedi DemoOrganizationsInitializer).
    private static final UUID OPT_ALPHA_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired ProviderQueryService providers;
    @Autowired CatalogQueryService catalog;

    @Test
    void candidatesAreOrderedBySameMunicipalityAdjacentAndOthers() {
        UUID measureId = catalog.activeMeasures().stream()
            .filter(m -> m.name().equals("Altro da definire"))
            .map(MeasureView::id)
            .findFirst()
            .orElseThrow();

        List<String> municipalities = providers.findProvidersOffering(measureId, OPT_ALPHA_ID).stream()
            .map(p -> p.municipality())
            .toList();

        assertThat(municipalities).containsExactly("Comune demo", "Comune confinante", "Altro comune");
        // L'OPT Beta dichiara «Altro da definire» e compare; l'OPT Alpha è la richiedente e non compare.
        assertThat(providers.findProvidersOffering(measureId, OPT_ALPHA_ID)).extracting(p -> p.displayName())
            .containsExactly("OPT Beta", "Operatore demo del Banco", "Centro PICUS");
    }
}
