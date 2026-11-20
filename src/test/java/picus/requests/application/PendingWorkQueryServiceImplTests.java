package picus.requests.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;
import picus.requests.api.PendingWork;
import picus.requests.domain.RecipientType;
import picus.requests.domain.RequestStatus;

@ExtendWith(MockitoExtension.class)
class PendingWorkQueryServiceImplTests {

    @Mock IdentityQueryService identity;
    @Mock RequestService requests;
    @Mock OutcomeNotificationService notifications;
    @InjectMocks PendingWorkQueryServiceImpl service;

    @Test
    void bancoCountsTheSubmittedRequestsInQueue() {
        as(UserRole.OPERATORE_BANCO);
        var row = new BancoRequestRow(UUID.randomUUID(), 1L, "Misura", RecipientType.SINGOLO,
            Instant.parse("2026-01-01T10:00:00Z"), RequestStatus.INVIATA, true, 1, 0);
        when(requests.listGroupedForBanco()).thenReturn(new BancoRequestList(
            List.of(row, row), List.of(), List.of(), List.of()));

        assertThat(service.forCurrentUser()).isEqualTo(new PendingWork(2, 0, 0));
    }

    @Test
    void optCountsOpenProposalsAndUnseenOutcomes() {
        as(UserRole.OPERATORE_OPT);
        when(requests.listPendingProposalsForCandidate()).thenReturn(Collections.nCopies(3, null));
        when(notifications.unseenCountForOpt()).thenReturn(4L);

        assertThat(service.forCurrentUser()).isEqualTo(new PendingWork(0, 3, 4));
    }

    @Test
    void operatorePagatoDalBancoCountsOnlyOpenProposals() {
        as(UserRole.OPERATORE_PAGATO_DAL_BANCO);
        when(requests.listPendingProposalsForCandidate()).thenReturn(Collections.nCopies(1, null));

        assertThat(service.forCurrentUser()).isEqualTo(new PendingWork(0, 1, 0));
    }

    @Test
    void adminHasNothingPending() {
        as(UserRole.AMMINISTRATORE_ACCOUNT);

        assertThat(service.forCurrentUser()).isEqualTo(PendingWork.none());
        verifyNoInteractions(requests, notifications);
    }

    private void as(UserRole role) {
        when(identity.currentUser()).thenReturn(new CurrentUser(UUID.randomUUID(), "utente", role, UUID.randomUUID()));
    }
}
