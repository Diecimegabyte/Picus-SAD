package picus.requests.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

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

@ExtendWith(MockitoExtension.class)
class PendingWorkQueryServiceImplTests {

    @Mock IdentityQueryService identity;
    @Mock RequestService requests;
    @Mock OutcomeNotificationService notifications;
    @Mock AppointmentService appointments;
    @Mock AppointmentNotificationService appointmentNotifications;
    @InjectMocks PendingWorkQueryServiceImpl service;

    @Test
    void bancoCountsTheSubmittedRequestsInQueueAndTheAppointmentsToSchedule() {
        as(UserRole.OPERATORE_BANCO);
        when(requests.countSubmittedForBanco()).thenReturn(2L);
        when(appointments.countToScheduleForBanco()).thenReturn(5L);

        assertThat(service.forCurrentUser()).isEqualTo(new PendingWork(2, 0, 0, 5, 0));
    }

    @Test
    void optCountsOpenProposalsAndUnseenOutcomes() {
        as(UserRole.OPERATORE_OPT);
        when(requests.countPendingProposalsForCandidate()).thenReturn(3L);
        when(notifications.unseenCountForOpt()).thenReturn(4L);
        when(appointmentNotifications.unseenCountForCurrentUser()).thenReturn(6L);

        assertThat(service.forCurrentUser()).isEqualTo(new PendingWork(0, 3, 4, 0, 6));
    }

    @Test
    void operatorePagatoDalBancoCountsOpenProposalsAndUnseenAppointments() {
        as(UserRole.OPERATORE_PAGATO_DAL_BANCO);
        when(requests.countPendingProposalsForCandidate()).thenReturn(1L);
        when(appointmentNotifications.unseenCountForCurrentUser()).thenReturn(2L);

        assertThat(service.forCurrentUser()).isEqualTo(new PendingWork(0, 1, 0, 0, 2));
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
