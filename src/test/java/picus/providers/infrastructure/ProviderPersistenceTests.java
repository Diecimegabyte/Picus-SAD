package picus.providers.infrastructure;

import static org.assertj.core.api.Assertions.*;
import jakarta.persistence.EntityManager;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.providers.api.ProviderQueryService;
import picus.providers.api.ProviderType;
import picus.providers.domain.*;

/** Con le dichiarazioni demo accese: le OPT erogatrici sono candidate solo per le misure che dichiarano (US-05). */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:providers-query", "picus.demo.offered-measures=true"})
@Transactional
class ProviderPersistenceTests {
    @Autowired ProviderRepository providers;
    @Autowired ProviderQueryService api;
    @Autowired CatalogQueryService catalog;
    @Autowired DemoProvidersInitializer initializer;
    @Autowired EntityManager entityManager;

    @Test void actualQuerySelectsOnlyMatchingOffersWithoutDuplicates() {
        UUID firstMeasure = UUID.randomUUID(), secondMeasure = UUID.randomUUID();
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID();
        providers.save(new Provider(a, "Provider A", ProviderKind.CENTRO_PICUS, "Comune A", Set.of(firstMeasure)));
        providers.save(new Provider(b, "Provider B", ProviderKind.OPERATORE_PAGATO_DAL_BANCO, "Comune B", Set.of(firstMeasure, secondMeasure)));
        providers.save(new Provider(c, "Provider C", ProviderKind.CENTRO_PICUS, "Comune C", Set.of(secondMeasure)));
        entityManager.flush(); entityManager.clear();
        assertThat(api.findProvidersOffering(firstMeasure)).extracting(p -> p.id()).containsExactly(a, b);
        assertThat(api.findProvidersOffering(secondMeasure)).extracting(p -> p.id()).containsExactly(b, c);
        assertThat(api.findProvidersOffering(UUID.randomUUID())).isEmpty();
        assertThat(api.findById(b).orElseThrow().type()).isEqualTo(ProviderType.OPERATORE_PAGATO_DAL_BANCO);
    }

    @Test void normalStartupSeedsThreeKindsAndRepeatedInitializationDoesNotDuplicateThem() {
        assertThat(api.findProvidersOffering(altro())).hasSize(3)
            .extracting(p -> p.type()).containsExactlyInAnyOrder(ProviderType.OPT_EROGATRICE,
                ProviderType.OPERATORE_PAGATO_DAL_BANCO, ProviderType.CENTRO_PICUS);
        initializer.run(null); initializer.run(null);
        entityManager.flush(); entityManager.clear();
        assertThat(api.findProvidersOffering(altro())).hasSize(3);
        assertThat(api.findById(DemoProvidersInitializer.CENTRO_ID).orElseThrow().displayName()).isEqualTo("Centro PICUS");
    }

    @Test void seededOffersFollowTheDecidedGrid() {
        var byName = catalog.activeMeasures().stream().collect(Collectors.toMap(MeasureView::name, MeasureView::id));
        assertThat(api.findProvidersOffering(byName.get("Accoglienza e ascolto"))).extracting(p -> p.displayName())
            .containsExactly("OPT Alpha", "OPT Beta", "Operatore demo di OPT Alpha");
        assertThat(api.findProvidersOffering(byName.get("Sostegno scolastico"))).extracting(p -> p.displayName())
            .containsExactly("OPT Beta");
        assertThat(api.findProvidersOffering(byName.get("Sostegno psicologico"))).extracting(p -> p.type())
            .containsExactlyInAnyOrder(ProviderType.CENTRO_PICUS, ProviderType.OPERATORE_PAGATO_DAL_BANCO);
        assertThat(api.findProvidersOffering(byName.get("Tutela legale"))).isEmpty();
    }

    UUID altro() { return catalog.activeMeasures().stream().filter(m -> m.name().equals("Altro da definire")).findFirst().orElseThrow().id(); }

    @Test void initializerDoesNotOverwriteAnExistingProvider() {
        providers.save(new Provider(DemoProvidersInitializer.CENTRO_ID, "Centro demo modificato", ProviderKind.CENTRO_PICUS,
            "Comune modificato", Set.of(catalog.activeMeasures().get(0).id())));
        entityManager.flush(); entityManager.clear();
        initializer.run(null);
        assertThat(api.findById(DemoProvidersInitializer.CENTRO_ID).orElseThrow().displayName()).isEqualTo("Centro demo modificato");
    }
}
