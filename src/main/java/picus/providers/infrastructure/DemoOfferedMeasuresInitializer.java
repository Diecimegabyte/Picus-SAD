package picus.providers.infrastructure;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import picus.catalog.api.CatalogQueryService;
import picus.providers.domain.OfferedMeasure;
import picus.providers.domain.OfferedMeasureRepository;
import picus.providers.domain.WeeklySlot;

/**
 * Dichiarazioni demo delle misure erogate dalle OPT, con fasce orarie settimanali (US-05).
 *
 * <p>Solo dati fittizi per la demo locale: caricamento idempotente, spento nei test tramite
 * {@code picus.demo.offered-measures}. Gira dopo catalogo e organizzazioni ({@code @Order}).
 */
@Component
@Profile("demo")
@ConditionalOnProperty(name = "picus.demo.offered-measures", havingValue = "true", matchIfMissing = true)
@Order(2)
@RequiredArgsConstructor
class DemoOfferedMeasuresInitializer implements ApplicationRunner {
    private static final UUID OPT_ALPHA_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OPT_BETA_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private final OfferedMeasureRepository offeredMeasures;
    private final CatalogQueryService catalog;

    @Override
    public void run(ApplicationArguments args) {
        declare(OPT_ALPHA_ID, "Accoglienza e ascolto",
                slot(DayOfWeek.MONDAY, "09:00", "13:00"),
                slot(DayOfWeek.WEDNESDAY, "09:00", "13:00"),
                slot(DayOfWeek.WEDNESDAY, "14:00", "17:00"));
        declare(OPT_ALPHA_ID, "Educativa alimentare", slot(DayOfWeek.THURSDAY, "15:00", "18:00"));
        declare(OPT_BETA_ID, "Accoglienza e ascolto", slot(DayOfWeek.MONDAY, "09:00", "13:00"));
        declare(OPT_BETA_ID, "Educativa alimentare", slot(DayOfWeek.TUESDAY, "09:00", "12:00"));
        declare(OPT_BETA_ID, "Altro da definire", slot(DayOfWeek.FRIDAY, "09:00", "12:00"));
        declare(OPT_BETA_ID, "Sostegno scolastico",
                slot(DayOfWeek.TUESDAY, "14:00", "18:00"),
                slot(DayOfWeek.FRIDAY, "14:00", "18:00"));
    }

    private void declare(UUID organizationId, String measureName, WeeklySlot... slots) {
        UUID measureId = catalog.activeMeasures().stream()
                .filter(m -> m.name().equals(measureName))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Misura demo assente: " + measureName))
                .id();
        if (offeredMeasures.findByOrganizationIdAndMeasureId(organizationId, measureId).isEmpty()) {
            offeredMeasures.save(new OfferedMeasure(organizationId, measureId, List.of(slots)));
        }
    }

    private static WeeklySlot slot(DayOfWeek day, String start, String end) {
        return new WeeklySlot(day, LocalTime.parse(start), LocalTime.parse(end));
    }
}