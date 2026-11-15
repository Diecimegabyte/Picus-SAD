package picus.providers.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.providers.api.OfferedMeasureView;
import picus.providers.api.ProviderType;
import picus.providers.api.ProviderView;
import picus.providers.domain.OfferedMeasure;
import picus.providers.domain.OfferedMeasureRepository;
import picus.providers.domain.TimeSlot;
import picus.providers.domain.WeeklySlot;

@ExtendWith(MockitoExtension.class)
class ProviderQueryServiceImplTests {

    private static final UUID ORG_ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MEASURE_1 = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    @Mock
    private OfferedMeasureRepository offeredMeasureRepository;

    @Mock
    private CatalogQueryService catalogQueryService;

    private ProviderQueryServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ProviderQueryServiceImpl(offeredMeasureRepository, catalogQueryService);
    }

    @Test
    void findOfferedMeasuresByOrganizationDenormalizesMeasureName() {
        OfferedMeasure offered = new OfferedMeasure(
            ORG_ALPHA,
            MEASURE_1,
            Set.of(new WeeklySlot(DayOfWeek.MONDAY, TimeSlot.MATTINA))
        );

        when(offeredMeasureRepository.findByOrganizationId(ORG_ALPHA)).thenReturn(List.of(offered));
        when(catalogQueryService.findById(MEASURE_1)).thenReturn(
            Optional.of(new MeasureView(MEASURE_1, "Sostegno psicologico", "Descrizione"))
        );

        List<OfferedMeasureView> result = service.findOfferedMeasuresByOrganization(ORG_ALPHA);

        assertThat(result).hasSize(1);
        OfferedMeasureView view = result.get(0);
        assertThat(view.organizationId()).isEqualTo(ORG_ALPHA);
        assertThat(view.measureId()).isEqualTo(MEASURE_1);
        assertThat(view.measureName()).isEqualTo("Sostegno psicologico");
        assertThat(view.slots()).hasSize(1);
        assertThat(view.slots().iterator().next().dayOfWeek()).isEqualTo(DayOfWeek.MONDAY);
        assertThat(view.slots().iterator().next().timeSlot()).isEqualTo("MATTINA");
    }

    @Test
    void findOfferedMeasuresByOrganizationReturnsEmptyListWhenNone() {
        when(offeredMeasureRepository.findByOrganizationId(ORG_ALPHA)).thenReturn(List.of());

        List<OfferedMeasureView> result = service.findOfferedMeasuresByOrganization(ORG_ALPHA);

        assertThat(result).isNotNull().isEmpty();
    }

    @Test
    void findProvidersOfferingReturnsProviders() {
        OfferedMeasure offered = new OfferedMeasure(
            ORG_ALPHA,
            MEASURE_1,
            Set.of(new WeeklySlot(DayOfWeek.MONDAY, TimeSlot.MATTINA))
        );

        when(offeredMeasureRepository.findByMeasureId(MEASURE_1)).thenReturn(List.of(offered));

        List<ProviderView> result = service.findProvidersOffering(MEASURE_1);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(ORG_ALPHA);
        assertThat(result.get(0).type()).isEqualTo(ProviderType.OPT_EROGATRICE);
    }
}
