package picus.providers.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;
import picus.providers.api.OfferedMeasureView;
import picus.organizations.api.OrganizationQueryService;
import picus.providers.domain.OfferedMeasure;
import picus.providers.domain.OfferedMeasureRepository;
import picus.providers.domain.WeeklySlot;

@ExtendWith(MockitoExtension.class)
class OfferedMeasureServiceTests {

    private static final UUID ORG_ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MEASURE_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final WeeklySlotDto SLOT_MON_AM = new WeeklySlotDto(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(13, 0));
    private static final WeeklySlotDto SLOT_FRI_PM = new WeeklySlotDto(DayOfWeek.FRIDAY, LocalTime.of(14, 0), LocalTime.of(18, 0));

    @Mock
    private OfferedMeasureRepository offeredMeasureRepository;

    @Mock
    private CatalogQueryService catalogQueryService;

    @Mock
    private IdentityQueryService identityQueryService;

    @Mock
    private OrganizationQueryService organizations;

    private OfferedMeasureService service;

    @BeforeEach
    void setUp() {
        service = new OfferedMeasureService(offeredMeasureRepository, catalogQueryService, identityQueryService, organizations);
    }

    private void authenticateAsOpt(UUID orgId) {
        when(identityQueryService.currentUser()).thenReturn(
            new CurrentUser(UUID.randomUUID(), "operatore-opt", UserRole.OPERATORE_OPT, orgId));
    }

    @Test
    void declareNewOfferedMeasureUsesAuthenticatedOptId() {
        authenticateAsOpt(ORG_ALPHA);
        when(catalogQueryService.activeMeasures()).thenReturn(
            List.of(new MeasureView(MEASURE_ID, "Accoglienza e ascolto", "Descrizione")));
        when(offeredMeasureRepository.findByOrganizationIdAndMeasureId(ORG_ALPHA, MEASURE_ID))
            .thenReturn(Optional.empty());

        DeclareOfferedMeasureCommand command = new DeclareOfferedMeasureCommand(MEASURE_ID, List.of(SLOT_MON_AM));
        service.declareOfferedMeasure(command);

        ArgumentCaptor<OfferedMeasure> captor = ArgumentCaptor.forClass(OfferedMeasure.class);
        verify(offeredMeasureRepository).save(captor.capture());
        OfferedMeasure saved = captor.getValue();
        assertThat(saved.getOrganizationId()).isEqualTo(ORG_ALPHA);
        assertThat(saved.getMeasureId()).isEqualTo(MEASURE_ID);
        assertThat(saved.getAvailabilitySlots()).containsExactly(new WeeklySlot(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(13, 0)));
    }

    @Test
    void updateSlotsIfMeasureAlreadyDeclared() {
        authenticateAsOpt(ORG_ALPHA);
        when(catalogQueryService.activeMeasures()).thenReturn(
            List.of(new MeasureView(MEASURE_ID, "Accoglienza e ascolto", "Descrizione")));

        OfferedMeasure existing = new OfferedMeasure(ORG_ALPHA, MEASURE_ID, List.of(new WeeklySlot(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(13, 0))));
        when(offeredMeasureRepository.findByOrganizationIdAndMeasureId(ORG_ALPHA, MEASURE_ID))
            .thenReturn(Optional.of(existing));

        DeclareOfferedMeasureCommand command = new DeclareOfferedMeasureCommand(MEASURE_ID, List.of(SLOT_FRI_PM));
        service.declareOfferedMeasure(command);

        verify(offeredMeasureRepository).save(existing);
        assertThat(existing.getAvailabilitySlots()).containsExactly(new WeeklySlot(DayOfWeek.FRIDAY, LocalTime.of(14, 0), LocalTime.of(18, 0)));
    }

    @Test
    void findMineSearchesOnlyTheAuthenticatedOptDeclarations() {
        authenticateAsOpt(ORG_ALPHA);
        when(offeredMeasureRepository.findByOrganizationIdAndMeasureId(ORG_ALPHA, MEASURE_ID))
            .thenReturn(Optional.empty());

        assertThat(service.findMine(MEASURE_ID)).isEmpty();
    }

    @Test
    void rejectsIfMeasureIsNotActiveInCatalog() {
        authenticateAsOpt(ORG_ALPHA);
        when(catalogQueryService.activeMeasures()).thenReturn(List.of());

        DeclareOfferedMeasureCommand command = new DeclareOfferedMeasureCommand(MEASURE_ID, List.of(SLOT_MON_AM));

        assertThatThrownBy(() -> service.declareOfferedMeasure(command))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("catalogo");

        verify(offeredMeasureRepository, never()).save(any());
    }

    @Test
    void rejectsIfSlotsAreEmptyOrNull() {
        authenticateAsOpt(ORG_ALPHA);

        assertThatThrownBy(() -> service.declareOfferedMeasure(new DeclareOfferedMeasureCommand(MEASURE_ID, null)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("capacità di erogazione");

        assertThatThrownBy(() -> service.declareOfferedMeasure(new DeclareOfferedMeasureCommand(MEASURE_ID, List.of())))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("capacità di erogazione");

        verify(offeredMeasureRepository, never()).save(any());
    }

    @Test
    void removesOfferedMeasureOfAuthenticatedOpt() {
        authenticateAsOpt(ORG_ALPHA);

        service.removeOfferedMeasure(MEASURE_ID);

        verify(offeredMeasureRepository).deleteByOrganizationIdAndMeasureId(ORG_ALPHA, MEASURE_ID);
    }

    @Test
    void myOfferedMeasuresReturnsListWithDenormalizedMeasureNames() {
        authenticateAsOpt(ORG_ALPHA);

        OfferedMeasure offered = new OfferedMeasure(ORG_ALPHA, MEASURE_ID, List.of(new WeeklySlot(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(13, 0))));
        when(offeredMeasureRepository.findByOrganizationId(ORG_ALPHA)).thenReturn(List.of(offered));
        when(catalogQueryService.findById(MEASURE_ID)).thenReturn(
            Optional.of(new MeasureView(MEASURE_ID, "Accoglienza e ascolto", "Descrizione")));

        List<OfferedMeasureView> myMeasures = service.myOfferedMeasures();

        assertThat(myMeasures).hasSize(1);
        OfferedMeasureView view = myMeasures.get(0);
        assertThat(view.organizationId()).isEqualTo(ORG_ALPHA);
        assertThat(view.measureId()).isEqualTo(MEASURE_ID);
        assertThat(view.measureName()).isEqualTo("Accoglienza e ascolto");
        assertThat(view.slots()).hasSize(1);
    }

    @Test
    void rejectsNonOptUser() {
        when(identityQueryService.currentUser()).thenReturn(
            new CurrentUser(UUID.randomUUID(), "operatore-banco", UserRole.OPERATORE_BANCO, null));

        DeclareOfferedMeasureCommand command = new DeclareOfferedMeasureCommand(MEASURE_ID, List.of(SLOT_MON_AM));

        assertThatThrownBy(() -> service.declareOfferedMeasure(command))
            .isInstanceOf(AccessDeniedException.class);

        assertThatThrownBy(() -> service.myOfferedMeasures())
            .isInstanceOf(AccessDeniedException.class);

        assertThatThrownBy(() -> service.removeOfferedMeasure(MEASURE_ID))
            .isInstanceOf(AccessDeniedException.class);
    }
    @ParameterizedTest
    @NullSource
    @EnumSource(value = UserRole.class, mode = EnumSource.Mode.EXCLUDE, names = "OPERATORE_BANCO")
    void rejectsGlobalReadBeforeAccessingDataForEveryOtherRole(UserRole role) {
        when(identityQueryService.currentUser()).thenReturn(role == null ? null :
            new CurrentUser(UUID.randomUUID(), "altro-utente", role, ORG_ALPHA));
        assertThatThrownBy(service::listForBanco).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(offeredMeasureRepository, catalogQueryService, organizations);
    }

    @Test
    void bancoCanReadADeclarationWithoutAnOrganizationOrCatalogEntry() {
        when(identityQueryService.currentUser()).thenReturn(
            new CurrentUser(UUID.randomUUID(), "banco", UserRole.OPERATORE_BANCO, null));
        when(offeredMeasureRepository.findAllForBanco()).thenReturn(List.of(
            new OfferedMeasure(ORG_ALPHA, MEASURE_ID, List.of(new WeeklySlot(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(13, 0))))));
        when(catalogQueryService.findById(MEASURE_ID)).thenReturn(Optional.empty());
        when(organizations.findById(ORG_ALPHA)).thenReturn(Optional.empty());
        assertThat(service.listForBanco()).singleElement().satisfies(view -> {
            assertThat(view.organizationName()).isEqualTo("OPT " + ORG_ALPHA);
            assertThat(view.measureName()).isEqualTo("Misura " + MEASURE_ID);
        });
    }

}
