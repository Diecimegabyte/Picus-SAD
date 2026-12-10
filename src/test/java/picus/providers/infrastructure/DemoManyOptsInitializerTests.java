package picus.providers.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationView;
import picus.providers.api.ProviderQueryService;

/** Il seed è spento nei test per default: qui lo si riaccende e si controllano le OPT demo caricate. */
@ActiveProfiles("demo")
@SpringBootTest(properties = {"picus.demo.many-opts=true", "spring.datasource.url=jdbc:h2:mem:many-opts"})
class DemoManyOptsInitializerTests {
    private static final String NAPOLI = "063049";

    @Autowired OrganizationQueryService organizations;
    @Autowired ProviderQueryService providers;
    @Autowired MunicipalityDirectory municipalities;

    @Test void seedsSixtyDemoOptsOnRealMunicipalitiesWithMeasures() {
        var demoOpts = IntStream.rangeClosed(1, 60)
                .mapToObj(i -> UUID.nameUUIDFromBytes(("picus-demo-opt-" + i).getBytes(StandardCharsets.UTF_8)))
                .map(organizations::findById)
                .map(Optional::orElseThrow)
                .toList();

        assertThat(demoOpts).hasSize(60).allSatisfy(opt -> {
            assertThat(municipalities.find(opt.municipalityCode())).isPresent();
            assertThat(providers.findOfferedMeasuresByOrganization(opt.id())).hasSizeBetween(1, 3);
        });
        assertThat(organizations.findById(UUID.nameUUIDFromBytes("picus-demo-opt-61".getBytes(StandardCharsets.UTF_8))))
                .isEmpty();

        Map<String, Long> perMunicipality = demoOpts.stream()
                .collect(Collectors.groupingBy(OrganizationView::municipalityCode, Collectors.counting()));
        assertThat(perMunicipality).containsEntry(NAPOLI, 12L);
        perMunicipality.forEach((code, count) -> {
            if (!code.equals(NAPOLI)) {
                assertThat(count).isLessThan(12L);
            }
        });
    }
}