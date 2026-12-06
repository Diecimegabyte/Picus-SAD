package picus.requests.application;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import picus.audit.api.AuditEventRecorder;
import picus.audit.api.AuditEventType;
import picus.audit.api.AuditTargetType;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;
import picus.providers.api.ProviderQueryService;
import picus.providers.api.ProviderType;
import picus.providers.api.ProviderView;
import picus.requests.domain.OutcomeNotificationRepository;
import picus.requests.domain.RecipientType;
import picus.requests.domain.RequestStatus;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

/** Risposta del candidato dal proprio account e divieto di risposta del Banco per i candidati con account. */
@ExtendWith(MockitoExtension.class)
class CandidateAnswerTests {
    @Mock ServiceRequestRepository repository;
    @Mock IdentityQueryService identity;
    @Mock ProviderQueryService providers;
    @Mock CatalogQueryService catalog;
    @Mock OutcomeNotificationRepository notifications;
    @Mock AuditEventRecorder auditEvents;
    RequestService service;
    static final UUID MEASURE_ID = UUID.randomUUID();
    UUID requestOrg = UUID.randomUUID(), optBeta = UUID.randomUUID(), optAlpha = UUID.randomUUID();
    UUID userId = UUID.randomUUID(), requestId = UUID.randomUUID(), providerId = UUID.randomUUID();
    ServiceRequest request;
    UUID proposalId;

    @BeforeEach void setup() {
        service = new RequestService(repository, identity, catalog, providers, notifications, auditEvents);
        request = new ServiceRequest(requestOrg, MEASURE_ID, RecipientType.NUCLEO, "Nota");
        ReflectionTestUtils.setField(request, "id", requestId);
        ReflectionTestUtils.setField(request, "number", 15L);
        request.takeCharge();
        proposalId = request.proposeToProvider(providerId);
    }

    void as(UserRole role, UUID organization) {
        when(identity.currentUser()).thenReturn(new CurrentUser(userId, "utente", role, organization));
    }

    @Test void optOwnerAcceptsFromItsAccountAndNotifiesRequestingOpt() {
        as(UserRole.OPERATORE_OPT, optBeta);
        when(providers.findProviderIdsAnsweredBy(null, optBeta)).thenReturn(List.of(providerId));
        when(repository.findByIdWithProposalsOf(requestId, List.of(providerId))).thenReturn(Optional.of(request));

        service.answerAsCandidate(requestId, proposalId, true);

        assertThat(request.getStatus()).isEqualTo(RequestStatus.ACCETTATA);
        verify(repository).save(request);
        verify(notifications).save(any());
        verify(auditEvents).record(AuditEventType.RICHIESTA_ACCETTATA, "utente",
                AuditTargetType.PRATICA, requestId.toString(), "Richiesta 00015");
    }

    @Test void candidateRefusalRecordsAuditEvent() {
        as(UserRole.OPERATORE_PAGATO_DAL_BANCO, null);
        when(providers.findProviderIdsAnsweredBy(userId, null)).thenReturn(List.of(providerId));
        when(repository.findByIdWithProposalsOf(requestId, List.of(providerId))).thenReturn(Optional.of(request));

        service.answerAsCandidate(requestId, proposalId, false);

        assertThat(request.getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        verify(auditEvents).record(AuditEventType.RICHIESTA_RIFIUTATA_DA_EROGATORE, "utente",
                AuditTargetType.PRATICA, requestId.toString(), "Richiesta 00015");
    }

    @Test void otherOptCannotAnswerAndNothingChanges() {
        as(UserRole.OPERATORE_OPT, optAlpha);
        when(providers.findProviderIdsAnsweredBy(null, optAlpha)).thenReturn(List.of());

        assertThatThrownBy(() -> service.answerAsCandidate(requestId, proposalId, true))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(request.getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        assertThat(request.getPendingProposalId()).isEqualTo(proposalId);
        verify(repository, never()).save(any());
        verify(notifications, never()).save(any());
        verifyNoInteractions(auditEvents);
    }

    @Test void bancoCannotRecordAnswerForOptLinkedCandidate() {
        as(UserRole.OPERATORE_BANCO, null);
        when(repository.findByIdForBanco(requestId)).thenReturn(Optional.of(request));
        when(providers.findById(providerId)).thenReturn(Optional.of(
                new ProviderView(providerId, "OPT Beta", ProviderType.OPT_EROGATRICE, "Comune demo", optBeta, null, 0)));

        assertThatThrownBy(() -> service.recordAcceptance(requestId, proposalId))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("Questo candidato risponde dal proprio account.");
        assertThat(request.getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        verify(repository, never()).save(any());
        verify(notifications, never()).save(any());
        verifyNoInteractions(auditEvents);
    }

    @Test void bancoStillRecordsAnswerForCentroPicus() {
        as(UserRole.OPERATORE_BANCO, null);
        when(repository.findByIdForBanco(requestId)).thenReturn(Optional.of(request));
        when(providers.findById(providerId)).thenReturn(Optional.of(
                new ProviderView(providerId, "Centro PICUS", ProviderType.CENTRO_PICUS, "Altro comune", null, null, 2)));

        service.recordAcceptance(requestId, proposalId);

        assertThat(request.getStatus()).isEqualTo(RequestStatus.ACCETTATA);
        verify(notifications).save(any());
        verify(auditEvents).record(AuditEventType.RICHIESTA_ACCETTATA, "utente",
                AuditTargetType.PRATICA, requestId.toString(), "Richiesta 00015");
    }

    @Test void operatorListsOnlyItsOwnOpenProposalsWithMinimumData() {
        as(UserRole.OPERATORE_PAGATO_DAL_BANCO, null);
        when(providers.findProviderIdsAnsweredBy(userId, null)).thenReturn(List.of(providerId));
        when(repository.findWithOpenProposalTo(List.of(providerId))).thenReturn(List.of(request));
        when(catalog.findById(MEASURE_ID)).thenReturn(Optional.of(new MeasureView(MEASURE_ID, "Sostegno psicologico", "D")));

        List<CandidateProposalView> pending = service.listPendingProposalsForCandidate();

        assertThat(pending).singleElement().satisfies(view -> {
            assertThat(view.requestId()).isEqualTo(requestId);
            assertThat(view.proposalId()).isEqualTo(proposalId);
            assertThat(view.measureName()).isEqualTo("Sostegno psicologico");
            assertThat(view.recipientLabel()).isEqualTo("Nucleo familiare");
        });
    }

    @Test void acceptedRequestIsAssignedOnlyToTheOptThatAcceptedIt() {
        as(UserRole.OPERATORE_OPT, optBeta);
        when(providers.findProviderIdsAnsweredBy(null, optBeta)).thenReturn(List.of(providerId));
        when(repository.findByIdWithProposalsOf(requestId, List.of(providerId))).thenReturn(Optional.of(request));
        service.answerAsCandidate(requestId, proposalId, true);

        when(repository.findWithAcceptedProposalTo(List.of(providerId))).thenReturn(List.of(request));
        when(catalog.findById(MEASURE_ID)).thenReturn(Optional.of(new MeasureView(MEASURE_ID, "Sostegno psicologico", "D")));
        assertThat(service.listAssignedToCandidate()).singleElement().satisfies(view -> {
            assertThat(view.measureName()).isEqualTo("Sostegno psicologico");
            assertThat(view.recipientLabel()).isEqualTo("Nucleo familiare");
            assertThat(view.note()).isEqualTo("Nota");
            assertThat(view.acceptedAt()).isNotNull();
        });

        as(UserRole.OPERATORE_OPT, optAlpha);
        when(providers.findProviderIdsAnsweredBy(null, optAlpha)).thenReturn(List.of());
        assertThat(service.listAssignedToCandidate()).isEmpty();
        verify(repository, times(1)).findWithAcceptedProposalTo(any());
    }
}