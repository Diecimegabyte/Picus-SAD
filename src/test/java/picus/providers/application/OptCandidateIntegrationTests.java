package picus.providers.application;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.providers.api.ProviderQueryService;
import picus.providers.api.ProviderView;
import picus.providers.domain.OfferedMeasure;
import picus.providers.domain.OfferedMeasureRepository;
import picus.providers.domain.WeeklySlot;

/** Le OPT erogatrici sono candidate per le misure che dichiarano (US-05), non per la griglia US-09. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:opt-candidates")
@Transactional
class OptCandidateIntegrationTests {
    // OPT Alpha e OPT Beta della demo (vedi DemoOrganizationsInitializer).
    private static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID BETA = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Autowired ProviderQueryService providers;
    @Autowired OfferedMeasureRepository offeredMeasures;
    @Autowired CatalogQueryService catalog;
    @Autowired EntityManager em;

    UUID measure() {
        return catalog.activeMeasures().stream().filter(m -> m.name().equals("Sostegno scolastico"))
            .findFirst().orElseThrow().id();
    }

    List<String> candidateNames(UUID measureId, UUID requester) {
        em.flush(); em.clear();
        return providers.findProvidersOffering(measureId, requester).stream().map(ProviderView::displayName).toList();
    }

    @Test
    void declaringOptBecomesCandidateAndRemovingTheDeclarationRemovesIt() {
        UUID measure = measure();
        assertThat(candidateNames(measure, ALPHA)).doesNotContain("OPT Beta");

        offeredMeasures.save(new OfferedMeasure(BETA, measure,
            List.of(new WeeklySlot(DayOfWeek.FRIDAY, LocalTime.of(14, 0), LocalTime.of(18, 0)))));
        assertThat(candidateNames(measure, ALPHA)).contains("OPT Beta");

        offeredMeasures.deleteByOrganizationIdAndMeasureId(BETA, measure);
        assertThat(candidateNames(measure, ALPHA)).doesNotContain("OPT Beta");
    }

    @Test
    void optIsNeverACandidateForItsOwnRequest() {
        UUID measure = measure();
        offeredMeasures.save(new OfferedMeasure(ALPHA, measure,
            List.of(new WeeklySlot(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(12, 0)))));
        offeredMeasures.save(new OfferedMeasure(BETA, measure,
            List.of(new WeeklySlot(DayOfWeek.FRIDAY, LocalTime.of(14, 0), LocalTime.of(18, 0)))));

        assertThat(candidateNames(measure, ALPHA)).contains("OPT Beta").doesNotContain("OPT Alpha");
        assertThat(candidateNames(measure, BETA)).contains("OPT Alpha").doesNotContain("OPT Beta");
    }
}
