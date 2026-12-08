package picus.providers.infrastructure;

import static org.assertj.core.api.Assertions.*;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import picus.providers.api.OfferedMeasureView;
import picus.providers.api.ProviderQueryService;
import picus.providers.api.WeeklySlotView;

/** Il seed è spento nei test per default: qui lo si riaccende e si controlla le dichiarazioni caricate. */
@ActiveProfiles("demo")
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:demo-offered", "picus.demo.offered-measures=true"})
class DemoOfferedMeasuresInitializerTests {
    private static final UUID OPT_ALPHA_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OPT_BETA_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Autowired ProviderQueryService providers;
    @Autowired DemoOfferedMeasuresInitializer initializer;

    @Test void seedsDeclarationsWithWeeklySlots() {
        assertThat(providers.findOfferedMeasuresByOrganization(OPT_ALPHA_ID)).hasSize(2);
        OfferedMeasureView accoglienza = providers.findOfferedMeasuresByOrganization(OPT_ALPHA_ID).stream()
                .filter(m -> m.measureName().equals("Accoglienza e ascolto")).findFirst().orElseThrow();
        assertThat(accoglienza.slots()).hasSize(3)
                .contains(new WeeklySlotView(DayOfWeek.WEDNESDAY, LocalTime.of(14, 0), LocalTime.of(17, 0)));

        assertThat(providers.findOfferedMeasuresByOrganization(OPT_BETA_ID))
                .extracting(OfferedMeasureView::measureName)
                .containsExactlyInAnyOrder("Sostegno scolastico", "Accoglienza e ascolto",
                        "Educativa alimentare", "Altro da definire");
        assertThat(providers.findOfferedMeasuresByOrganization(OPT_BETA_ID))
                .filteredOn(m -> m.measureName().equals("Sostegno scolastico")).singleElement()
                .satisfies(m -> assertThat(m.slots()).hasSize(2));
    }

    @Test void runningAgainDoesNotDuplicate() throws Exception {
        initializer.run(null);

        assertThat(providers.findOfferedMeasuresByOrganization(OPT_ALPHA_ID)).hasSize(2);
        assertThat(providers.findOfferedMeasuresByOrganization(OPT_BETA_ID)).hasSize(4);
    }
}