package picus.providers.infrastructure;

import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationView;
import picus.providers.domain.OfferedMeasure;
import picus.providers.domain.OfferedMeasureRepository;
import picus.providers.domain.Provider;
import picus.providers.domain.ProviderKind;
import picus.providers.domain.ProviderRepository;
import picus.providers.domain.WeeklySlot;

/**
 * Profili e misure delle OPT demo in più ({@code DemoManyOptsInitializer}), per la mappa del Banco.
 *
 * <p>Solo per la demo locale, spento nei test tramite {@code picus.demo.many-opts}. Non conosce l'elenco dei comuni:
 * legge le OPT per identificativo deterministico e si ferma alla prima mancante. Ogni OPT dichiara 1–3 misure
 * del catalogo con fasce settimanali, scelte in modo deterministico. Gira dopo organizzazioni ed erogatori.
 */
@Component
@Profile("demo")
@ConditionalOnProperty(name = "picus.demo.many-opts", havingValue = "true", matchIfMissing = false)
@Order(3)
@RequiredArgsConstructor
class DemoManyOptsOfferedMeasuresInitializer implements ApplicationRunner {
    private static final List<DayOfWeek> WORKDAYS = List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);

    private final ProviderRepository providers;
    private final OfferedMeasureRepository offeredMeasures;
    private final CatalogQueryService catalog;
    private final OrganizationQueryService organizations;

    @Override
    public void run(ApplicationArguments args) {
        List<MeasureView> measures = catalog.activeMeasures();
        for (int i = 1; ; i++) {
            Optional<OrganizationView> organization = organizations.findById(organizationId(i));
            if (organization.isEmpty()) {
                return;
            }
            createProviderIfMissing(i, organization.get());
            declareMeasuresIfMissing(i, measures);
        }
    }

    private void createProviderIfMissing(int i, OrganizationView organization) {
        UUID providerId = UUID.nameUUIDFromBytes(("picus-demo-opt-provider-" + i).getBytes(StandardCharsets.UTF_8));
        if (!providers.existsById(providerId)) {
            providers.save(new Provider(providerId, organization.name(), ProviderKind.OPT_EROGATRICE,
                    organization.municipality(), Set.of(), organization.id(), null));
        }
    }

    private void declareMeasuresIfMissing(int i, List<MeasureView> measures) {
        UUID organizationId = organizationId(i);
        if (!offeredMeasures.findByOrganizationId(organizationId).isEmpty()) {
            return;
        }
        // Seed fisso per OPT: le misure cambiano da un'OPT all'altra ma restano uguali a ogni avvio.
        List<MeasureView> pool = new ArrayList<>(measures);
        Collections.shuffle(pool, new Random(i));
        for (int j = 0; j < 1 + i % 3; j++) {
            offeredMeasures.save(new OfferedMeasure(organizationId, pool.get(j).id(), slots(i, j)));
        }
    }

    /** Una fascia al mattino o al pomeriggio, e una seconda nel pomeriggio di un altro giorno per metà dei casi. */
    private static List<WeeklySlot> slots(int i, int j) {
        int day = (i + j) % WORKDAYS.size();
        boolean morning = (i + j) % 2 == 0;
        LocalTime start = morning ? LocalTime.of(9, 0) : LocalTime.of(14, 0);
        List<WeeklySlot> slots = new ArrayList<>(List.of(
                new WeeklySlot(WORKDAYS.get(day), start, start.plusHours(3))));
        if (morning) {
            slots.add(new WeeklySlot(WORKDAYS.get((day + 2) % WORKDAYS.size()), LocalTime.of(15, 0),
                    LocalTime.of(18, 0)));
        }
        return slots;
    }

    /** Stesso identificativo di {@code DemoManyOptsInitializer}, che è in un altro modulo. */
    private static UUID organizationId(int i) {
        return UUID.nameUUIDFromBytes(("picus-demo-opt-" + i).getBytes(StandardCharsets.UTF_8));
    }
}