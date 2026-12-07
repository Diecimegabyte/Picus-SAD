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
import picus.organizations.api.Municipality;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationView;
import picus.organizations.api.OrganizationType;

@ExtendWith(MockitoExtension.class)
class ProviderQueryServiceImplTests {

    private static final UUID ORG_ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID ORG_BETA = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID MEASURE_1 = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    @Mock
    private OfferedMeasureRepository offeredMeasureRepository;

    @Mock
    private CatalogQueryService catalogQueryService;

    @Mock
    private ProviderRepository providerRepository;

    @Mock
    private OrganizationQueryService organizationQueryService;

    @Mock
    private MunicipalityDirectory directory;

    private ProviderQueryServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ProviderQueryServiceImpl(providerRepository, offeredMeasureRepository,
            catalogQueryService, organizationQueryService, directory);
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
            "Comune demo", Set.of(), ORG_BETA, null);
        when(offeredMeasureRepository.findByMeasureId(MEASURE_1)).thenReturn(List.of(declaredBy(ORG_BETA)));
        when(providerRepository.findByOrganizationIdIn(List.of(ORG_BETA))).thenReturn(List.of(provider));

        List<ProviderView> result = service.findProvidersOffering(MEASURE_1);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(providerId).isNotEqualTo(ORG_ALPHA);
        assertThat(result.get(0).displayName()).isEqualTo("OPT erogatrice demo");
        assertThat(result.get(0).municipality()).isEqualTo("Comune demo");
        assertThat(result.get(0).type()).isEqualTo(ProviderType.OPT_EROGATRICE);
        assertThat(result.get(0).organizationId()).isEqualTo(ORG_BETA);
    }

    @Test
    void optProfileIsCandidateOnlyWhileItsOrganizationDeclaresTheMeasure() {
        Provider beta = new Provider(UUID.randomUUID(), "OPT Beta", ProviderKind.OPT_EROGATRICE, "Comune demo",
            Set.of(), ORG_BETA, null);
        when(providerRepository.findByOrganizationIdIn(List.of(ORG_BETA))).thenReturn(List.of(beta));
        when(offeredMeasureRepository.findByMeasureId(MEASURE_1)).thenReturn(List.of(), List.of(declaredBy(ORG_BETA)));

        assertThat(service.findProvidersOffering(MEASURE_1)).isEmpty();
        assertThat(service.findProvidersOffering(MEASURE_1)).extracting(ProviderView::displayName)
            .containsExactly("OPT Beta");
    }

    @Test
    void requestingOptIsNeverACandidateForItsOwnRequest() {
        UUID alphaProfileId = UUID.fromString("66666666-6666-6666-6666-666666666666");
        when(organizationQueryService.findAllOpts()).thenReturn(List.of(
            new OrganizationView(ORG_ALPHA, "OPT Alpha", "Comune demo", OrganizationType.OPT, "063049")));
        when(offeredMeasureRepository.findByMeasureId(MEASURE_1)).thenReturn(List.of(declaredBy(ORG_ALPHA), declaredBy(ORG_BETA)));
        when(providerRepository.findByOrganizationIdIn(List.of(ORG_ALPHA, ORG_BETA))).thenReturn(List.of(
            new Provider(alphaProfileId, "OPT Alpha", ProviderKind.OPT_EROGATRICE, "Comune demo", Set.of(), ORG_ALPHA, null),
            new Provider(UUID.randomUUID(), "OPT Beta", ProviderKind.OPT_EROGATRICE, "Comune demo", Set.of(), ORG_BETA, null)));

        assertThat(service.findProvidersOffering(MEASURE_1, ORG_ALPHA)).extracting(ProviderView::organizationId)
            .containsExactly(ORG_BETA);
    }

    private static OfferedMeasure declaredBy(UUID organizationId) {
        return new OfferedMeasure(organizationId, MEASURE_1,
            List.of(new WeeklySlot(DayOfWeek.TUESDAY, LocalTime.of(14, 0), LocalTime.of(18, 0))));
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

    @Test
    void candidatesAreOrderedBySameMunicipalityThenAdjacentMunicipality() {
        UUID sameId = UUID.fromString("aaaaaaaa-1111-1111-1111-111111111111");
        UUID adjacentId = UUID.fromString("aaaaaaaa-2222-2222-2222-222222222222");
        UUID distantId = UUID.fromString("aaaaaaaa-3333-3333-3333-333333333333");
        UUID sameOrgId = UUID.fromString("11111111-2222-2222-2222-222222222222");
        when(organizationQueryService.findAllOpts()).thenReturn(List.of(
            new OrganizationView(ORG_ALPHA, "OPT Alpha", "Napoli", OrganizationType.OPT, "063049"),
            new OrganizationView(sameOrgId, "OPT Same", "Napoli", OrganizationType.OPT, "063049")));
        when(providerRepository.findOffering(MEASURE_1)).thenReturn(List.of(
            new Provider(distantId, "Distant", ProviderKind.CENTRO_PICUS, "Salerno", Set.of(MEASURE_1)),
            new Provider(adjacentId, "Adjacent", ProviderKind.OPERATORE_PAGATO_DAL_BANCO,
                "Pozzuoli", Set.of(MEASURE_1))));
        when(directory.findByName("Salerno")).thenReturn(Optional.of(new Municipality("065116", "Salerno", "065", "SA")));
        when(directory.findByName("Pozzuoli")).thenReturn(Optional.of(new Municipality("063060", "Pozzuoli", "063", "NA")));
        when(directory.areAdjacent("063049", "063060")).thenReturn(true);
        when(directory.areAdjacent("063049", "065116")).thenReturn(false);
        when(offeredMeasureRepository.findByMeasureId(MEASURE_1)).thenReturn(List.of(declaredBy(sameOrgId)));
        when(providerRepository.findByOrganizationIdIn(List.of(sameOrgId))).thenReturn(List.of(
            new Provider(sameId, "Same", ProviderKind.OPT_EROGATRICE, "Napoli", Set.of(), sameOrgId, null)));

        List<ProviderView> ordered = service.findProvidersOffering(MEASURE_1, ORG_ALPHA);

        assertThat(ordered).extracting(ProviderView::municipality)
            .containsExactly("Napoli", "Pozzuoli", "Salerno");
        // Senza comuni coperti il comune più vicino è la sede.
        assertThat(ordered).extracting(ProviderView::nearestMunicipality)
            .containsExactly("Napoli", "Pozzuoli", "Salerno");
    }

    @Test
    void optCandidateIsRankedAndShownByItsOrganizationsCurrentMunicipality() {
        UUID optProfileId = UUID.fromString("77777777-1111-1111-1111-111111111111");
        UUID centroId = UUID.fromString("77777777-2222-2222-2222-222222222222");
        // Il profilo dice ancora Salerno, ma l'OPT ora è a Napoli: vale il comune dell'organizzazione.
        when(organizationQueryService.findAllOpts()).thenReturn(List.of(
            new OrganizationView(ORG_ALPHA, "OPT Alpha", "Napoli", OrganizationType.OPT, "063049"),
            new OrganizationView(ORG_BETA, "OPT Beta", "Napoli", OrganizationType.OPT, "063049")));
        when(providerRepository.findOffering(MEASURE_1)).thenReturn(List.of(
            new Provider(centroId, "Centro", ProviderKind.CENTRO_PICUS, "Casoria", Set.of(MEASURE_1))));
        when(directory.findByName("Casoria")).thenReturn(Optional.of(new Municipality("063023", "Casoria", "063", "NA")));
        when(directory.areAdjacent("063049", "063023")).thenReturn(true);
        when(offeredMeasureRepository.findByMeasureId(MEASURE_1)).thenReturn(List.of(declaredBy(ORG_BETA)));
        when(providerRepository.findByOrganizationIdIn(List.of(ORG_BETA))).thenReturn(List.of(
            new Provider(optProfileId, "OPT Beta", ProviderKind.OPT_EROGATRICE, "Salerno", Set.of(), ORG_BETA, null)));

        List<ProviderView> ordered = service.findProvidersOffering(MEASURE_1, ORG_ALPHA);

        assertThat(ordered).extracting(ProviderView::displayName).containsExactly("OPT Beta", "Centro");
        assertThat(ordered.get(0).municipality()).isEqualTo("Napoli");
    }

    @Test
    void operatorIsRankedBySameMunicipalityWhenOneCoveredCodeIsTheRequestingOne() {
        Provider operator = new Provider(UUID.randomUUID(), "Operatore Banco", ProviderKind.OPERATORE_PAGATO_DAL_BANCO,
            "Salerno", Set.of(), null, UUID.randomUUID());
        operator.updateCoverage("Operatore Banco", "Salerno", Set.of("063049"), Set.of(MEASURE_1));
        when(organizationQueryService.findAllOpts()).thenReturn(List.of(
            new OrganizationView(ORG_ALPHA, "OPT Alpha", "Napoli", OrganizationType.OPT, "063049")));
        when(providerRepository.findOffering(MEASURE_1)).thenReturn(List.of(operator));
        when(directory.findByName("Salerno")).thenReturn(Optional.of(new Municipality("065116", "Salerno", "065", "SA")));
        when(directory.areAdjacent("063049", "065116")).thenReturn(false);
        when(directory.find("063049")).thenReturn(Optional.of(new Municipality("063049", "Napoli", "063", "NA")));

        // Lavora a Napoli, comune della richiesta: la pagina lo mostra lì, con la sede a parte.
        assertThat(service.findProvidersOffering(MEASURE_1, ORG_ALPHA)).singleElement().satisfies(view -> {
            assertThat(view.proximityRank()).isZero();
            assertThat(view.nearestMunicipality()).isEqualTo("Napoli");
            assertThat(view.municipality()).isEqualTo("Salerno");
        });
    }

    @Test
    void operatorIsRankedAsAdjacentWhenOneCoveredCodeIsAdjacentToTheRequestingOne() {
        Provider operator = new Provider(UUID.randomUUID(), "Operatore Banco", ProviderKind.OPERATORE_PAGATO_DAL_BANCO,
            "Salerno", Set.of(), null, UUID.randomUUID());
        operator.updateCoverage("Operatore Banco", "Salerno", Set.of("063060"), Set.of(MEASURE_1));
        when(organizationQueryService.findAllOpts()).thenReturn(List.of(
            new OrganizationView(ORG_ALPHA, "OPT Alpha", "Napoli", OrganizationType.OPT, "063049")));
        when(providerRepository.findOffering(MEASURE_1)).thenReturn(List.of(operator));
        when(directory.findByName("Salerno")).thenReturn(Optional.of(new Municipality("065116", "Salerno", "065", "SA")));
        when(directory.areAdjacent("063049", "065116")).thenReturn(false);
        when(directory.areAdjacent("063049", "063060")).thenReturn(true);
        when(directory.find("063060")).thenReturn(Optional.of(new Municipality("063060", "Pozzuoli", "063", "NA")));

        assertThat(service.findProvidersOffering(MEASURE_1, ORG_ALPHA)).singleElement().satisfies(view -> {
            assertThat(view.proximityRank()).isEqualTo(1);
            assertThat(view.nearestMunicipality()).isEqualTo("Pozzuoli");
        });
    }

    @Test
    void operatorOfAnOptIsCandidateForOtherOptsAndRankedOnItsOwnMunicipality() {
        Provider operator = new Provider(UUID.randomUUID(), "Operatore Alpha", ProviderKind.OPERATORE_OPT,
            "Pozzuoli", Set.of(MEASURE_1), ORG_ALPHA, null);
        when(organizationQueryService.findAllOpts()).thenReturn(List.of(
            new OrganizationView(ORG_BETA, "OPT Beta", "Pozzuoli", OrganizationType.OPT, "063060")));
        when(providerRepository.findOffering(MEASURE_1)).thenReturn(List.of(operator));
        when(directory.findByName("Pozzuoli")).thenReturn(Optional.of(new Municipality("063060", "Pozzuoli", "063", "NA")));

        assertThat(service.findProvidersOffering(MEASURE_1, ORG_BETA)).singleElement().satisfies(view -> {
            assertThat(view.type()).isEqualTo(ProviderType.OPERATORE_OPT);
            assertThat(view.organizationId()).isEqualTo(ORG_ALPHA);
            assertThat(view.proximityRank()).isZero();
        });
    }

    @Test
    void operatorOfAnOptIsNotACandidateForItsOwnOpt() {
        Provider operator = new Provider(UUID.randomUUID(), "Operatore Alpha", ProviderKind.OPERATORE_OPT,
            "Pozzuoli", Set.of(MEASURE_1), ORG_ALPHA, null);
        when(organizationQueryService.findAllOpts()).thenReturn(List.of(
            new OrganizationView(ORG_ALPHA, "OPT Alpha", "Napoli", OrganizationType.OPT, "063049")));
        when(providerRepository.findOffering(MEASURE_1)).thenReturn(List.of(operator));

        assertThat(service.findProvidersOffering(MEASURE_1, ORG_ALPHA)).isEmpty();
    }
}
