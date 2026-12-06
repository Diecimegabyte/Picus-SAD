package picus.requests.application;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import java.lang.reflect.RecordComponent;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import picus.audit.api.AuditEventRecorder;
import picus.audit.api.AuditEventType;
import picus.audit.api.AuditTargetType;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.identity.api.*;
import picus.providers.api.ProviderQueryService;
import picus.providers.api.ProviderType;
import picus.providers.api.ProviderView;
import picus.requests.domain.*;

@ExtendWith(MockitoExtension.class)
class RequestServiceTests {
    @Mock ServiceRequestRepository repository;
    @Mock IdentityQueryService identity;
    @Mock ProviderQueryService providers;
    @Mock CatalogQueryService catalog;
    @Mock OutcomeNotificationRepository notifications;
    @Mock AuditEventRecorder auditEvents;
    static final UUID MEASURE_ID = UUID.randomUUID();
    RequestService service;
    UUID org = UUID.randomUUID(), userId = UUID.randomUUID(), id = UUID.randomUUID();

    @BeforeEach void setup() {
        service = new RequestService(repository, identity, catalog, providers, notifications, auditEvents);
        lenient().when(catalog.activeMeasures()).thenReturn(List.of(new MeasureView(MEASURE_ID, "Tutela legale", "Descrizione")));
        lenient().when(repository.countAcceptedProposalsByProviderId(any())).thenReturn(Map.of());
    }
    void as(UserRole role, UUID organization) { when(identity.currentUser()).thenReturn(new CurrentUser(userId,"utente",role,organization)); }
    ServiceRequest request() { return new ServiceRequest(org,MEASURE_ID,RecipientType.NUCLEO,"Nota"); }

    @ParameterizedTest @EnumSource(value=UserRole.class, names="OPERATORE_OPT", mode=EnumSource.Mode.EXCLUDE)
    void nonOptCannotAccessOptUseCases(UserRole role) {
        as(role,null);
        assertThatThrownBy(() -> service.listForOpt()).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.findForOpt(id)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.submitRequest(new SubmitRequestCommand(MEASURE_ID,RecipientType.SINGOLO,"Nota"))).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.listOutcomeHistoryForOpt()).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(repository, providers, auditEvents);
    }

    @ParameterizedTest @EnumSource(value=UserRole.class, names="OPERATORE_BANCO", mode=EnumSource.Mode.EXCLUDE)
    void nonBancoCannotAccessAnyGlobalUseCase(UserRole role) {
        as(role, role==UserRole.OPERATORE_OPT?org:null);
        assertThatThrownBy(() -> service.listForBanco()).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.findForBanco(id)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.takeCharge(id)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.proposeToProvider(id,UUID.randomUUID())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.recordProviderRefusal(id,UUID.randomUUID())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.recordAcceptance(id,UUID.randomUUID())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.rejectRequest(id,"Motivo")).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.listProposalHistoryForBanco(List.of(ProposalStatus.ACCEPTED), 0)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.countSubmittedForBanco()).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(repository, providers, auditEvents);
    }

    @Test void missingOrganizationFailsClosed() {
        as(UserRole.OPERATORE_OPT,null);
        assertThatThrownBy(() -> service.listForOpt()).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(repository, providers, auditEvents);
    }

    @Test void apiCannotSelectAnotherOrganization() {
        as(UserRole.OPERATORE_OPT,org);
        assertThatThrownBy(() -> service.entitiesForOpt(UUID.randomUUID())).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(repository, providers, auditEvents);
    }

    @Test void missingRequestsAreEmptyForOptButNotFoundForBancoMutation() {
        as(UserRole.OPERATORE_OPT,org);
        when(repository.findByIdAndOrganizationId(id,org)).thenReturn(Optional.empty());
        assertThat(service.findForOpt(id)).isEmpty();
        as(UserRole.OPERATORE_BANCO,null);
        when(repository.findByIdForBanco(id)).thenReturn(Optional.empty());
        assertThat(service.findForBanco(id)).isEmpty();
        assertThatThrownBy(() -> service.takeCharge(id)).isInstanceOf(RequestNotFoundException.class);
        verify(repository,never()).save(any());
        verifyNoInteractions(auditEvents);
    }

    @Test void bancoTransitionsRecordAuditEventsWithoutSensitiveData() {
        as(UserRole.OPERATORE_BANCO, null);
        ServiceRequest request = request();
        ReflectionTestUtils.setField(request, "id", id);
        ReflectionTestUtils.setField(request, "number", 42L);
        UUID providerId = UUID.randomUUID();
        when(repository.findOldestSubmittedForBanco()).thenReturn(Optional.of(request));
        when(repository.findByIdForBanco(id)).thenReturn(Optional.of(request));
        when(providers.findProvidersOffering(MEASURE_ID, org)).thenReturn(List.of(
                new ProviderView(providerId, "Centro PICUS", ProviderType.CENTRO_PICUS, "Napoli", null, null, 2)));
        when(providers.findById(providerId)).thenReturn(Optional.of(
                new ProviderView(providerId, "Centro PICUS", ProviderType.CENTRO_PICUS, "Napoli", null, null, 2)));

        service.takeCharge(id);
        verify(auditEvents).record(AuditEventType.RICHIESTA_PRESA_IN_CARICO, "utente",
                AuditTargetType.PRATICA, id.toString(), "Richiesta 00042");

        UUID firstProposal = service.proposeToProvider(id, providerId);
        verify(auditEvents).record(AuditEventType.RICHIESTA_PROPOSTA, "utente",
                AuditTargetType.PRATICA, id.toString(), "Richiesta 00042");

        service.recordProviderRefusal(id, firstProposal);
        verify(auditEvents).record(AuditEventType.RICHIESTA_RIFIUTATA_DA_EROGATORE, "utente",
                AuditTargetType.PRATICA, id.toString(), "Richiesta 00042");

        service.rejectRequest(id, "Motivazione riservata");
        verify(auditEvents).record(AuditEventType.RICHIESTA_RIFIUTATA, "utente",
                AuditTargetType.PRATICA, id.toString(), "Richiesta 00042");
    }

    @Test void bancoActionsFollowQueueAndStatus() {
        as(UserRole.OPERATORE_BANCO,null);
        ServiceRequest first = request();
        ServiceRequest second = request();
        ReflectionTestUtils.setField(first, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(second, "id", UUID.randomUUID());
        when(repository.findOldestSubmittedIdForBanco()).thenReturn(Optional.of(first.getId()));
        when(repository.findByIdForBanco(first.getId())).thenReturn(Optional.of(first));
        ReflectionTestUtils.setField(second, "number", 35L);
        when(repository.findByIdForBanco(second.getId())).thenReturn(Optional.of(second));

        assertThat(service.findForBanco(first.getId())).hasValueSatisfying(d -> {
            assertThat(d.actions().canTakeCharge()).isTrue();
            assertThat(d.actions().waitingInQueue()).isFalse();
        });
        assertThat(service.findForBanco(second.getId())).hasValueSatisfying(d -> {
            assertThat(d.actions().canTakeCharge()).isFalse();
            assertThat(d.actions().waitingInQueue()).isTrue();
        });
    }

    ServiceRequest withStatus(RequestStatus status) {
        ServiceRequest request = request();
        ReflectionTestUtils.setField(request, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(request, "status", status);
        return request;
    }

    @Test void bancoListGroupsByStatusAndOpensOnlyTheHeadOfTheQueue() {
        as(UserRole.OPERATORE_BANCO,null);
        ServiceRequest head = withStatus(RequestStatus.INVIATA);
        ServiceRequest working = withStatus(RequestStatus.IN_LAVORAZIONE);
        ServiceRequest second = withStatus(RequestStatus.INVIATA);
        ServiceRequest olderAccepted = withStatus(RequestStatus.ACCETTATA);
        ServiceRequest accepted = withStatus(RequestStatus.ACCETTATA);
        ServiceRequest rejected = withStatus(RequestStatus.RIFIUTATA);
        ReflectionTestUtils.setField(head, "number", 21L);
        ReflectionTestUtils.setField(second, "number", 35L);
        when(repository.findOpenForBanco()).thenReturn(List.of(head, working, second));
        when(repository.findLatestForBanco(RequestStatus.ACCETTATA, 0, RequestService.CLOSED_SHOWN)).thenReturn(List.of(accepted, olderAccepted));
        when(repository.findLatestForBanco(RequestStatus.RIFIUTATA, 0, RequestService.CLOSED_SHOWN)).thenReturn(List.of(rejected));
        when(repository.countByStatusForBanco(RequestStatus.ACCETTATA)).thenReturn(120L);
        when(repository.countByStatusForBanco(RequestStatus.RIFIUTATA)).thenReturn(1L);

        BancoRequestList list = service.listGroupedForBanco();

        assertThat(list.submitted()).extracting(BancoRequestRow::id, BancoRequestRow::number,
                        BancoRequestRow::canOpen, BancoRequestRow::queuePosition)
                .containsExactly(tuple(head.getId(), 21L, true, 1), tuple(second.getId(), 35L, false, 2));
        assertThat(list.inProgress()).extracting(BancoRequestRow::id, BancoRequestRow::canOpen, BancoRequestRow::queuePosition)
                .containsExactly(tuple(working.getId(), true, null));
        assertThat(list.accepted()).extracting(BancoRequestRow::id).containsExactly(olderAccepted.getId(), accepted.getId());
        assertThat(list.acceptedTotal()).isEqualTo(120L);
        assertThat(list.rejectedTotal()).isEqualTo(1L);
        assertThat(list.rejected()).extracting(BancoRequestRow::id).containsExactly(rejected.getId());
        assertThat(list.accepted()).allMatch(BancoRequestRow::canOpen);
    }

    @Test void closedPagesAreReservedToBancoAndStopAtTheLastOne() {
        as(UserRole.OPERATORE_OPT,org);
        assertThatThrownBy(() -> service.listClosedForBanco(RequestStatus.RIFIUTATA, 0)).isInstanceOf(RuntimeException.class);
        verifyNoInteractions(repository);
        as(UserRole.OPERATORE_BANCO,null);
        assertThatThrownBy(() -> service.listClosedForBanco(RequestStatus.INVIATA, 0)).isInstanceOf(IllegalArgumentException.class);
        when(repository.countByStatusForBanco(RequestStatus.RIFIUTATA)).thenReturn((long) RequestService.CLOSED_SHOWN);

        assertThat(service.listClosedForBanco(RequestStatus.RIFIUTATA, Integer.MAX_VALUE).rows()).isEmpty();
        assertThat(service.listClosedForBanco(RequestStatus.RIFIUTATA, 1).hasNext()).isFalse();
        verify(repository, never()).findLatestForBanco(any(),
                anyInt(), anyInt());
    }

    @Test void bancoDetailCarriesArrivalNumberAndQueueWait() {
        as(UserRole.OPERATORE_BANCO,null);
        ServiceRequest head = withStatus(RequestStatus.INVIATA);
        ServiceRequest second = withStatus(RequestStatus.INVIATA);
        when(repository.findOldestSubmittedIdForBanco()).thenReturn(Optional.of(head.getId()));
        ReflectionTestUtils.setField(second, "number", 35L);
        when(repository.findByIdForBanco(second.getId())).thenReturn(Optional.of(second));

        assertThat(service.findForBanco(second.getId())).hasValueSatisfying(d -> {
            assertThat(d.number()).isEqualTo(35L);
            assertThat(d.actions().waitingInQueue()).isTrue();
        });
    }

    @Test void detailsCarryMeasureNameOrFallback() {
        as(UserRole.OPERATORE_OPT,org);
        when(repository.findByIdAndOrganizationId(id,org)).thenReturn(Optional.of(request()));
        when(catalog.findById(MEASURE_ID)).thenReturn(Optional.of(new MeasureView(MEASURE_ID, "Tutela legale", "Descrizione")));
        assertThat(service.findForOpt(id)).hasValueSatisfying(d -> assertThat(d.measureName()).isEqualTo("Tutela legale"));
        when(catalog.findById(MEASURE_ID)).thenReturn(Optional.empty());
        assertThat(service.findForOpt(id)).hasValueSatisfying(d -> assertThat(d.measureName()).isEqualTo("Misura non presente nel catalogo"));
    }

    @Test void invalidReferencesAreRejectedBeforeSaving() {
        as(UserRole.OPERATORE_OPT,org);
        assertThatThrownBy(() -> service.submitRequest(new SubmitRequestCommand(UUID.randomUUID(),RecipientType.SINGOLO,"Nota"))).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(repository, providers, auditEvents);
        as(UserRole.OPERATORE_BANCO,null);
        when(repository.findByIdForBanco(id)).thenReturn(Optional.of(request()));
        assertThatThrownBy(() -> service.proposeToProvider(id,UUID.randomUUID())).isInstanceOf(IllegalArgumentException.class);
        verify(providers).findProvidersOffering(MEASURE_ID, org);
        verify(repository, never()).save(any());
        verifyNoInteractions(auditEvents);
    }

    @Test void apiUsesOnlyScopedRepositoryMethods() {
        as(UserRole.OPERATORE_OPT,org);
        when(repository.findByOrganizationId(org)).thenReturn(List.of(request()));
        when(repository.findByIdAndOrganizationId(id,org)).thenReturn(Optional.of(request()));
        var api=new RequestQueryServiceImpl(service);
        assertThat(api.findByRequestingOrganization(org)).hasSize(1);
        var view=api.findById(id).orElseThrow();
        assertThat(view.requestingOrganizationId()).isEqualTo(org);
        assertThat(view.state()).isEqualTo(picus.requests.api.RequestState.INVIATA);
        assertThat(view.measureId()).isEqualTo(MEASURE_ID);
        verify(repository,never()).findAllForBanco();
        verify(repository,never()).findByIdForBanco(any());
    }

    @Test void requestingOptOwnProfileIsRejectedBecauseItIsNotInTheCandidateList() {
        as(UserRole.OPERATORE_BANCO,null);
        var request = request(); request.takeCharge();
        when(repository.findByIdForBanco(id)).thenReturn(Optional.of(request));
        UUID ownProfile = UUID.randomUUID(), other = UUID.randomUUID();
        when(providers.findProvidersOffering(request.getMeasureId(), org)).thenReturn(List.of(
                new ProviderView(other, "OPT Beta", ProviderType.OPT_EROGATRICE, "Comune demo", UUID.randomUUID(), null, 0)));

        assertThatThrownBy(() -> service.proposeToProvider(id, ownProfile))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("erogatore che offre la misura");
        assertThat(request.getProposals()).isEmpty();
        verify(repository, never()).save(any());
        verifyNoInteractions(auditEvents);
    }

    @Test void proposalMustMatchTheMeasureOfTheLoadedRequest() {
        as(UserRole.OPERATORE_BANCO,null);
        var request = request(); request.takeCharge();
        ReflectionTestUtils.setField(request, "id", id);
        when(repository.findByIdForBanco(id)).thenReturn(Optional.of(request));
        UUID eligible = UUID.randomUUID(), incompatible = UUID.randomUUID();
        when(providers.findProvidersOffering(request.getMeasureId(), org)).thenReturn(List.of(
                new ProviderView(eligible, "Erogatore compatibile", ProviderType.OPT_EROGATRICE, "Comune demo", null, null, 0)));
        assertThatThrownBy(() -> service.proposeToProvider(id,incompatible)).isInstanceOf(IllegalArgumentException.class);
        assertThat(request.getProposals()).isEmpty();
        verify(repository,never()).save(any());
        UUID proposalId = service.proposeToProvider(id,eligible);
        assertThat(request.getPendingProposalId()).isEqualTo(proposalId);
        assertThat(request.getProposals().getFirst().getProviderId()).isEqualTo(eligible);
        verify(repository).save(request);
        verify(auditEvents).record(eq(AuditEventType.RICHIESTA_PROPOSTA), eq("utente"),
                eq(AuditTargetType.PRATICA), eq(id.toString()), any());
    }

    @Test void bancoHistoryMapsTheRepositoryPageWithProviderNamesAndDates() {
        as(UserRole.OPERATORE_BANCO, null);
        UUID alpha = UUID.randomUUID(), beta = UUID.randomUUID();
        ServiceRequest request = request();
        request.takeCharge();
        request.recordProviderRefusal(request.proposeToProvider(alpha));
        request.recordAcceptance(request.proposeToProvider(beta));
        RequestProposal refused = request.getProposals().get(0), accepted = request.getProposals().get(1);
        when(repository.findResolvedProposalsForBanco(List.of(ProposalStatus.ACCEPTED, ProposalStatus.REFUSED), 2, RequestService.HISTORY_PAGE_SIZE))
                .thenReturn(new ResolvedProposalPage(List.of(new ResolvedProposalPage.Item(request, accepted),
                        new ResolvedProposalPage.Item(request, refused)), true));
        when(providers.findById(alpha)).thenReturn(Optional.of(new ProviderView(alpha, "OPT Alfa", ProviderType.OPT_EROGATRICE, "Comune demo", null, null, 2)));
        when(providers.findById(beta)).thenReturn(Optional.of(new ProviderView(beta, "Centro demo", ProviderType.CENTRO_PICUS, "Altro comune", null, null, 2)));

        ProposalHistoryPage page = service.listProposalHistoryForBanco(
                List.of(ProposalStatus.ACCEPTED, ProposalStatus.PENDING, ProposalStatus.REFUSED), 2);

        assertThat(page.page()).isEqualTo(2);
        assertThat(page.hasNext()).isTrue();
        assertThat(page.rows()).extracting(ProposalHistoryRow::outcome, ProposalHistoryRow::providerName)
                .containsExactly(tuple(ProposalStatus.ACCEPTED, "Centro demo"), tuple(ProposalStatus.REFUSED, "OPT Alfa"));
        assertThat(page.rows()).allSatisfy(row -> {
            assertThat(row.proposedAt()).isNotNull();
            assertThat(row.resolvedAt()).isNotNull();
        });
    }

    @Test void candidateHistoryAsksOnlyForProposalsToItsOwnProviders() {
        as(UserRole.OPERATORE_OPT, org);
        UUID mine = UUID.randomUUID();
        ServiceRequest request = request();
        request.takeCharge();
        request.recordProviderRefusal(request.proposeToProvider(mine));
        when(providers.findProviderIdsAnsweredBy(null, org)).thenReturn(List.of(mine));
        when(repository.findResolvedProposalsTo(List.of(mine), List.of(ProposalStatus.REFUSED), 0, RequestService.HISTORY_PAGE_SIZE))
                .thenReturn(new ResolvedProposalPage(List.of(new ResolvedProposalPage.Item(request, request.getProposals().getFirst())), false));

        assertThat(service.listProposalHistoryForCandidate(List.of(ProposalStatus.REFUSED), 0).rows()).singleElement().satisfies(row -> {
            assertThat(row.outcome()).isEqualTo(ProposalStatus.REFUSED);
            assertThat(row.providerName()).isEqualTo("Erogatore non presente nell'elenco");
        });
    }

    @Test void candidateWithoutProvidersHasEmptyHistoryWithoutQueries() {
        as(UserRole.OPERATORE_OPT, org);
        when(providers.findProviderIdsAnsweredBy(null, org)).thenReturn(List.of());

        assertThat(service.listProposalHistoryForCandidate(List.of(ProposalStatus.ACCEPTED), 0).rows()).isEmpty();
        verify(repository, never()).findResolvedProposalsTo(any(), any(), anyInt(), anyInt());
    }

    @Test void outOfRangeHistoryPagesAreNormalizedOrShortCircuitedBeforeQuery() {
        as(UserRole.OPERATORE_BANCO, null);
        when(repository.findResolvedProposalsForBanco(List.of(ProposalStatus.ACCEPTED), 0, RequestService.HISTORY_PAGE_SIZE))
                .thenReturn(new ResolvedProposalPage(List.of(), false));

        ProposalHistoryPage negativeBanco = service.listProposalHistoryForBanco(List.of(ProposalStatus.ACCEPTED), -5);
        assertThat(negativeBanco.page()).isZero();
        verify(repository).findResolvedProposalsForBanco(List.of(ProposalStatus.ACCEPTED), 0, RequestService.HISTORY_PAGE_SIZE);

        ProposalHistoryPage tooHighBanco = service.listProposalHistoryForBanco(
                List.of(ProposalStatus.ACCEPTED), RequestService.MAX_HISTORY_PAGE + 1);
        assertThat(tooHighBanco.rows()).isEmpty();
        assertThat(tooHighBanco.hasNext()).isFalse();
        assertThat(tooHighBanco.page()).isEqualTo(RequestService.MAX_HISTORY_PAGE + 1);
        verify(repository, never()).findResolvedProposalsForBanco(
                any(), eq(RequestService.MAX_HISTORY_PAGE + 1), anyInt());

        ProposalHistoryPage maxIntBanco = service.listProposalHistoryForBanco(
                List.of(ProposalStatus.ACCEPTED), Integer.MAX_VALUE);
        assertThat(maxIntBanco.rows()).isEmpty();
        assertThat(maxIntBanco.hasNext()).isFalse();
        assertThat(maxIntBanco.page()).isEqualTo(Integer.MAX_VALUE);
        verify(repository, never()).findResolvedProposalsForBanco(
                any(), eq(Integer.MAX_VALUE), anyInt());

        as(UserRole.OPERATORE_OPT, org);
        UUID mine = UUID.randomUUID();
        when(providers.findProviderIdsAnsweredBy(null, org)).thenReturn(List.of(mine));
        when(repository.findResolvedProposalsTo(List.of(mine), List.of(ProposalStatus.REFUSED), 0, RequestService.HISTORY_PAGE_SIZE))
                .thenReturn(new ResolvedProposalPage(List.of(), false));

        ProposalHistoryPage negativeCandidate = service.listProposalHistoryForCandidate(List.of(ProposalStatus.REFUSED), -3);
        assertThat(negativeCandidate.page()).isZero();
        verify(repository).findResolvedProposalsTo(List.of(mine), List.of(ProposalStatus.REFUSED), 0, RequestService.HISTORY_PAGE_SIZE);

        ProposalHistoryPage tooHighCandidate = service.listProposalHistoryForCandidate(
                List.of(ProposalStatus.REFUSED), RequestService.MAX_HISTORY_PAGE + 1);
        assertThat(tooHighCandidate.rows()).isEmpty();
        assertThat(tooHighCandidate.hasNext()).isFalse();
        verify(repository, never()).findResolvedProposalsTo(
                any(), any(), eq(RequestService.MAX_HISTORY_PAGE + 1), anyInt());

        ProposalHistoryPage maxIntCandidate = service.listProposalHistoryForCandidate(
                List.of(ProposalStatus.REFUSED), Integer.MAX_VALUE);
        assertThat(maxIntCandidate.rows()).isEmpty();
        assertThat(maxIntCandidate.hasNext()).isFalse();
        assertThat(maxIntCandidate.page()).isEqualTo(Integer.MAX_VALUE);
        verify(repository, never()).findResolvedProposalsTo(
                any(), any(), eq(Integer.MAX_VALUE), anyInt());
    }

    @Test void historyPageAtMaxLimitSuppressesHasNext() {
        as(UserRole.OPERATORE_BANCO, null);
        when(repository.findResolvedProposalsForBanco(
                List.of(ProposalStatus.ACCEPTED), RequestService.MAX_HISTORY_PAGE, RequestService.HISTORY_PAGE_SIZE))
                .thenReturn(new ResolvedProposalPage(List.of(), true));
        when(repository.findResolvedProposalsForBanco(
                List.of(ProposalStatus.ACCEPTED), RequestService.MAX_HISTORY_PAGE - 1, RequestService.HISTORY_PAGE_SIZE))
                .thenReturn(new ResolvedProposalPage(List.of(), true));

        ProposalHistoryPage atLimitBanco = service.listProposalHistoryForBanco(
                List.of(ProposalStatus.ACCEPTED), RequestService.MAX_HISTORY_PAGE);
        assertThat(atLimitBanco.page()).isEqualTo(RequestService.MAX_HISTORY_PAGE);
        assertThat(atLimitBanco.hasNext()).isFalse();

        ProposalHistoryPage beforeLimitBanco = service.listProposalHistoryForBanco(
                List.of(ProposalStatus.ACCEPTED), RequestService.MAX_HISTORY_PAGE - 1);
        assertThat(beforeLimitBanco.page()).isEqualTo(RequestService.MAX_HISTORY_PAGE - 1);
        assertThat(beforeLimitBanco.hasNext()).isTrue();

        as(UserRole.OPERATORE_OPT, org);
        UUID mine = UUID.randomUUID();
        when(providers.findProviderIdsAnsweredBy(null, org)).thenReturn(List.of(mine));
        when(repository.findResolvedProposalsTo(
                List.of(mine), List.of(ProposalStatus.REFUSED), RequestService.MAX_HISTORY_PAGE, RequestService.HISTORY_PAGE_SIZE))
                .thenReturn(new ResolvedProposalPage(List.of(), true));

        ProposalHistoryPage atLimitCandidate = service.listProposalHistoryForCandidate(
                List.of(ProposalStatus.REFUSED), RequestService.MAX_HISTORY_PAGE);
        assertThat(atLimitCandidate.page()).isEqualTo(RequestService.MAX_HISTORY_PAGE);
        assertThat(atLimitCandidate.hasNext()).isFalse();
    }

    @Test void optOutcomeHistoryShowsDecisionsAndDatesWithoutProviderNames() {
        as(UserRole.OPERATORE_OPT, org);
        ServiceRequest accepted = request();
        accepted.takeCharge();
        accepted.recordAcceptance(accepted.proposeToProvider(UUID.randomUUID()));
        ServiceRequest rejected = request();
        rejected.takeCharge();
        rejected.recordProviderRefusal(rejected.proposeToProvider(UUID.randomUUID()));
        rejected.reject("Motivo");
        ServiceRequest open = request();
        ReflectionTestUtils.setField(accepted, "resolvedAt", Instant.parse("2026-03-01T10:00:00Z"));
        ReflectionTestUtils.setField(rejected, "resolvedAt", Instant.parse("2026-03-02T10:00:00Z"));
        when(repository.findByOrganizationId(org)).thenReturn(List.of(accepted, open, rejected));
        when(catalog.findById(MEASURE_ID)).thenReturn(Optional.of(new MeasureView(MEASURE_ID, "Tutela legale", "D")));

        List<OutcomeHistoryRow> outcomes = service.listOutcomeHistoryForOpt();

        assertThat(outcomes).extracting(OutcomeHistoryRow::outcome, OutcomeHistoryRow::decidedAt)
                .containsExactly(
                        tuple(RequestStatus.RIFIUTATA, Instant.parse("2026-03-02T10:00:00Z")),
                        tuple(RequestStatus.ACCETTATA, Instant.parse("2026-03-01T10:00:00Z")));
        assertThat(outcomes).allSatisfy(row -> assertThat(row.measureName()).isEqualTo("Tutela legale"));
        verifyNoInteractions(providers);
        assertThat(OutcomeHistoryRow.class.getRecordComponents()).extracting(RecordComponent::getName)
                .doesNotContain("providerName", "candidate");
    }

    @Test
    void waitingDaysCountsWholeDaysAndNeverGoesNegative() {
        Instant arrival = Instant.parse("2026-01-01T10:00:00Z");
        assertThat(RequestService.daysBetween(arrival, arrival)).isZero();
        assertThat(RequestService.daysBetween(arrival, arrival.plus(Duration.ofDays(3)).plus(Duration.ofHours(5)))).isEqualTo(3);
        assertThat(RequestService.daysBetween(arrival, arrival.minus(Duration.ofDays(2)))).isZero();
    }
}