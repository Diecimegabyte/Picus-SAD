package picus.providers.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.DayOfWeek;
import java.time.LocalTime;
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
import picus.providers.domain.Provider;
import picus.providers.domain.ProviderKind;
import picus.providers.domain.ProviderRepository;
import picus.providers.domain.OfferedMeasureRepository;
import picus.providers.domain.WeeklySlot;

@ExtendWith(MockitoExtension.class)
class ProviderQueryServiceImplTests {

    private static final UUID ORG_ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MEASURE_1 = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    @Mock
    private OfferedMeasureRepository offeredMeasureRepository;

    @Mock
    private CatalogQueryService catalogQueryService;

    @Mock
    private ProviderRepository providerRepository;

    private ProviderQueryServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ProviderQueryServiceImpl(providerRepository, offeredMeasureRepository, catalogQueryService);
    }

    @Test
    void findOfferedMeasuresByOrganizationDenormalizesMeasureName() {
        OfferedMeasure offered = new OfferedMeasure(
            ORG_ALPHA,
            MEASURE_1,
            List.of(new WeeklySlot(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(13, 0)))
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
        assertThat(view.slots().iterator().next().startTime()).isEqualTo(LocalTime.of(8, 0));
    }

    @Test
    void findOfferedMeasuresByOrganizationReturnsEmptyListWhenNone() {
        when(offeredMeasureRepository.findByOrganizationId(ORG_ALPHA)).thenReturn(List.of());

        List<OfferedMeasureView> result = service.findOfferedMeasuresByOrganization(ORG_ALPHA);

        assertThat(result).isNotNull().isEmpty();
    }

    @Test
    void findProvidersOfferingPreservesProfileIdentityAndDetails() {
        UUID providerId = UUID.fromString("55555555-5555-5555-5555-555555555555");
        Provider provider = new Provider(providerId, "OPT erogatrice demo", ProviderKind.OPT_EROGATRICE,
            "Comune demo", Set.of(MEASURE_1));
        when(providerRepository.findOffering(MEASURE_1)).thenReturn(List.of(provider));

        List<ProviderView> result = service.findProvidersOffering(MEASURE_1);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(providerId).isNotEqualTo(ORG_ALPHA);
        assertThat(result.get(0).displayName()).isEqualTo("OPT erogatrice demo");
        assertThat(result.get(0).municipality()).isEqualTo("Comune demo");
        assertThat(result.get(0).type()).isEqualTo(ProviderType.OPT_EROGATRICE);
    }

    @Test
    void nullOrganizationReturnsEmptyAndUnknownMeasureKeepsTheReference() {
        assertThat(service.findOfferedMeasuresByOrganization(null)).isEmpty();
        OfferedMeasure offered = new OfferedMeasure(ORG_ALPHA, MEASURE_1,
            List.of(new WeeklySlot(DayOfWeek.FRIDAY, LocalTime.of(14, 0), LocalTime.of(18, 0))));
        when(offeredMeasureRepository.findByOrganizationId(ORG_ALPHA)).thenReturn(List.of(offered));
        when(catalogQueryService.findById(MEASURE_1)).thenReturn(Optional.empty());

        assertThat(service.findOfferedMeasuresByOrganization(ORG_ALPHA)).singleElement()
            .satisfies(view -> assertThat(view.measureName()).isEqualTo("Misura " + MEASURE_1));
    }
}
