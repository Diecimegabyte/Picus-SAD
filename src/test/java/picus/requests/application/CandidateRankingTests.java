package picus.requests.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import picus.audit.api.AuditEventRecorder;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;
import picus.providers.api.ProviderQueryService;
import picus.providers.api.ProviderType;
import picus.providers.api.ProviderView;
import picus.providers.api.WeeklySlotView;
import picus.requests.domain.OutcomeNotificationRepository;
import picus.requests.domain.ProviderLoad;
import picus.requests.domain.RecipientType;
import picus.requests.domain.RequestStatus;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

/**
 * Verifica i criteri di ordinamento US-08b (#12):
 * 1. A parità di prossimità: OPERATORE_PAGATO_DAL_BANCO prima di OPT_EROGATRICE.
 * 2. A parità di tipo: chi ha meno proposte ACCEPTED (carico minore) va per primo.
 * 3. Il Centro PICUS va in testa se non ci sono altri erogatori in zona.
 */
@ExtendWith(MockitoExtension.class)
class CandidateRankingTests {

    @Mock ServiceRequestRepository repository;
    @Mock IdentityQueryService identity;
    @Mock ProviderQueryService providers;
    @Mock CatalogQueryService catalog;
    @Mock OutcomeNotificationRepository notifications;
    @Mock AuditEventRecorder auditEvents;

    static final UUID MEASURE_ID = UUID.randomUUID();
    static final UUID ORG_ID = UUID.randomUUID();

    RequestService service;

    @BeforeEach
    void setup() {
        service = new RequestService(repository, identity, catalog, providers, notifications, event -> {}, auditEvents,
            new ProposalReminders(3, "http://localhost:8081"));
        lenient().when(identity.currentUser())
            .thenReturn(new CurrentUser(UUID.randomUUID(), "banco", UserRole.OPERATORE_BANCO, null));
        lenient().when(catalog.findById(MEASURE_ID))
            .thenReturn(Optional.of(new MeasureView(MEASURE_ID, "Tutela legale", "D")));
        lenient().when(repository.countAcceptedProposalsByProviderId(any())).thenReturn(Map.of());
    }

    private ServiceRequest inProgressRequest() {
        ServiceRequest r = new ServiceRequest(ORG_ID, MEASURE_ID, RecipientType.SINGOLO, "nota");
        ReflectionTestUtils.setField(r, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(r, "status", RequestStatus.IN_LAVORAZIONE);
        return r;
    }

    private static ProviderView pv(UUID id, ProviderType type, int rank) {
        return new ProviderView(id, type.name(), type, "Comune demo", null, null, rank);
    }

    // ── Criterio 1: a parità di prossimità, OPERATORE_PAGATO_DAL_BANCO prima di OPT_EROGATRICE ──

    @Test
    void criterion1_operatoreBeforeOptAtSameProximity() {
        UUID optId = UUID.randomUUID();
        UUID operatoreId = UUID.randomUUID();
        ServiceRequest request = inProgressRequest();
        when(repository.findByIdForBanco(request.getId())).thenReturn(Optional.of(request));
        // Entrambi rank 0 (stesso comune): l'OPT è lista prima ma il Banco deve mettere l'Operatore per primo.
        when(providers.findProvidersOffering(MEASURE_ID, ORG_ID)).thenReturn(List.of(
            pv(optId, ProviderType.OPT_EROGATRICE, 0),
            pv(operatoreId, ProviderType.OPERATORE_PAGATO_DAL_BANCO, 0)));

        List<ProviderView> candidates = service.findForBanco(request.getId())
            .orElseThrow().candidates();

        assertThat(candidates).extracting(ProviderView::id)
            .containsExactly(operatoreId, optId);
    }

    @Test
    void criterion1_prossimitaStillDominatesType() {
        // Un OPT in rank 0 batte un Operatore in rank 1.
        UUID optSameId = UUID.randomUUID();
        UUID operatoreAdjId = UUID.randomUUID();
        ServiceRequest request = inProgressRequest();
        when(repository.findByIdForBanco(request.getId())).thenReturn(Optional.of(request));
        when(providers.findProvidersOffering(MEASURE_ID, ORG_ID)).thenReturn(List.of(
            pv(optSameId, ProviderType.OPT_EROGATRICE, 0),
            pv(operatoreAdjId, ProviderType.OPERATORE_PAGATO_DAL_BANCO, 1)));

        List<ProviderView> candidates = service.findForBanco(request.getId())
            .orElseThrow().candidates();

        assertThat(candidates).extracting(ProviderView::id)
            .containsExactly(optSameId, operatoreAdjId);
    }

    // ── Criterio 2: a parità di prossimità e tipo, chi ha meno proposte ACCEPTED va per primo ──

    @Test
    void criterion2_lowerLoadGoesFirst() {
        UUID busyId = UUID.randomUUID();
        UUID freeId = UUID.randomUUID();
        ServiceRequest request = inProgressRequest();
        when(repository.findByIdForBanco(request.getId())).thenReturn(Optional.of(request));
        // Entrambi OPT, rank 1: busy ha 5 accettazioni, free ne ha 1.
        when(providers.findProvidersOffering(MEASURE_ID, ORG_ID)).thenReturn(List.of(
            pv(busyId, ProviderType.OPT_EROGATRICE, 1),
            pv(freeId, ProviderType.OPT_EROGATRICE, 1)));
        when(repository.countAcceptedProposalsByProviderId(any()))
            .thenReturn(Map.of(busyId, 5L, freeId, 1L));

        List<ProviderView> candidates = service.findForBanco(request.getId())
            .orElseThrow().candidates();

        assertThat(candidates).extracting(ProviderView::id)
            .containsExactly(freeId, busyId);
    }

    @Test
    void criterion2_zeroLoadBeatsNonZero() {
        UUID loadedId = UUID.randomUUID();
        UUID freshId = UUID.randomUUID();
        ServiceRequest request = inProgressRequest();
        when(repository.findByIdForBanco(request.getId())).thenReturn(Optional.of(request));
        when(providers.findProvidersOffering(MEASURE_ID, ORG_ID)).thenReturn(List.of(
            pv(loadedId, ProviderType.OPERATORE_PAGATO_DAL_BANCO, 0),
            pv(freshId, ProviderType.OPERATORE_PAGATO_DAL_BANCO, 0)));
        // loadedId ha una accettazione, freshId non compare nella mappa → 0
        when(repository.countAcceptedProposalsByProviderId(any()))
            .thenReturn(Map.of(loadedId, 2L));

        List<ProviderView> candidates = service.findForBanco(request.getId())
            .orElseThrow().candidates();

        assertThat(candidates).extracting(ProviderView::id)
            .containsExactly(freshId, loadedId);
    }

    // ── Criterio 3: fallback remoto del Centro PICUS ──

    @Test
    void criterion3_centroBeforeOthersWhenAllDistant() {
        UUID optDistantId = UUID.randomUUID();
        UUID centroId = UUID.randomUUID();
        ServiceRequest request = inProgressRequest();
        when(repository.findByIdForBanco(request.getId())).thenReturn(Optional.of(request));
        // Tutti rank 2: il Centro PICUS deve finire primo.
        when(providers.findProvidersOffering(MEASURE_ID, ORG_ID)).thenReturn(List.of(
            pv(optDistantId, ProviderType.OPT_EROGATRICE, 2),
            pv(centroId, ProviderType.CENTRO_PICUS, 2)));

        List<ProviderView> candidates = service.findForBanco(request.getId())
            .orElseThrow().candidates();

        assertThat(candidates).extracting(ProviderView::id)
            .containsExactly(centroId, optDistantId);
    }

    @Test
    void criterion3_centroIsLastWhenThereAreNearbyProviders() {
        UUID optSameId = UUID.randomUUID();
        UUID centroId = UUID.randomUUID();
        ServiceRequest request = inProgressRequest();
        when(repository.findByIdForBanco(request.getId())).thenReturn(Optional.of(request));
        // OPT è rank 0, Centro è rank 2: Centro deve stare dopo.
        when(providers.findProvidersOffering(MEASURE_ID, ORG_ID)).thenReturn(List.of(
            pv(centroId, ProviderType.CENTRO_PICUS, 2),
            pv(optSameId, ProviderType.OPT_EROGATRICE, 0)));

        List<ProviderView> candidates = service.findForBanco(request.getId())
            .orElseThrow().candidates();

        assertThat(candidates).extracting(ProviderView::id)
            .containsExactly(optSameId, centroId);
    }

    @Test
    void criterion3_centroIsLastEvenWhenItIsInTheSameMunicipality() {
        UUID operatoreAdjId = UUID.randomUUID();
        UUID centroId = UUID.randomUUID();
        UUID distantOptId = UUID.randomUUID();
        ServiceRequest request = inProgressRequest();
        when(repository.findByIdForBanco(request.getId())).thenReturn(Optional.of(request));
        // Il Centro rimane un fallback remoto anche se è nello stesso comune.
        when(providers.findProvidersOffering(MEASURE_ID, ORG_ID)).thenReturn(List.of(
            pv(centroId, ProviderType.CENTRO_PICUS, 0),
            pv(operatoreAdjId, ProviderType.OPERATORE_PAGATO_DAL_BANCO, 1),
            pv(distantOptId, ProviderType.OPT_EROGATRICE, 2)));

        List<ProviderView> candidates = service.findForBanco(request.getId())
            .orElseThrow().candidates();

        assertThat(candidates).extracting(ProviderView::id)
            .containsExactly(operatoreAdjId, distantOptId, centroId);
    }

    // ── Suggerito è il primo della lista riordinata ──

    @Test
    void suggestedIsAlwaysFirstAfterRanking() {
        UUID operatoreId = UUID.randomUUID();
        UUID optId = UUID.randomUUID();
        ServiceRequest request = inProgressRequest();
        when(repository.findByIdForBanco(request.getId())).thenReturn(Optional.of(request));
        when(providers.findProvidersOffering(MEASURE_ID, ORG_ID)).thenReturn(List.of(
            pv(optId, ProviderType.OPT_EROGATRICE, 0),
            pv(operatoreId, ProviderType.OPERATORE_PAGATO_DAL_BANCO, 0)));

        BancoRequestDetails details = service.findForBanco(request.getId()).orElseThrow();

        // Dopo il ranking US-08b l'operatore è primo → è il suggerito.
        assertThat(details.suggestedProviderId()).isEqualTo(operatoreId);
    }

    // ── US-31: capacità dichiarata e carico mostrati per ogni candidato ──

    @Test
    void us31_eachCandidateCarriesDeclaredSlotsAndLoad() {
        UUID optProvider = UUID.randomUUID();
        UUID optOrg = UUID.randomUUID();
        UUID centro = UUID.randomUUID();
        ServiceRequest request = inProgressRequest();
        when(repository.findByIdForBanco(request.getId())).thenReturn(Optional.of(request));
        when(providers.findProvidersOffering(MEASURE_ID, ORG_ID)).thenReturn(List.of(
            new ProviderView(optProvider, "OPT Beta", ProviderType.OPT_EROGATRICE, "Napoli", optOrg, null, 0),
            pv(centro, ProviderType.CENTRO_PICUS, 2)));
        when(providers.findDeclaredSlotsByOrganization(MEASURE_ID)).thenReturn(Map.of(optOrg,
            List.of(new WeeklySlotView(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(12, 0)))));
        when(repository.loadByProviderId(any(), any(), any())).thenReturn(Map.of(optProvider, new ProviderLoad(3, 1)));

        Map<UUID, CandidateLoad> loads = service.findForBanco(request.getId()).orElseThrow().candidateLoads();

        assertThat(loads.get(optProvider)).isEqualTo(new CandidateLoad(List.of("lun 08:00–12:00"), 3, 1));
        // Il Centro non dichiara fasce e non ha pratiche: la voce c'è comunque, a zero.
        assertThat(loads.get(centro)).isEqualTo(CandidateLoad.NONE);
    }

    @Test
    void us31_quarterStartsOnFirstDayOfCalendarQuarter() {
        assertThat(RequestService.quarterStart(LocalDate.of(2026, 12, 6))).isEqualTo(LocalDate.of(2026, 10, 1));
        assertThat(RequestService.quarterStart(LocalDate.of(2026, 3, 31))).isEqualTo(LocalDate.of(2026, 1, 1));
        assertThat(RequestService.quarterStart(LocalDate.of(2026, 4, 1))).isEqualTo(LocalDate.of(2026, 4, 1));
    }
}
