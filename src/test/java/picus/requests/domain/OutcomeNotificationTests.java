package picus.requests.domain;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class OutcomeNotificationTests {
    @ParameterizedTest
    @EnumSource(value = RequestStatus.class, names = {"INVIATA", "IN_LAVORAZIONE"})
    void onlyFinalStatesGenerateNotifications(RequestStatus status) {
        var request = mock(ServiceRequest.class);
        when(request.getStatus()).thenReturn(status);
        assertThatThrownBy(() -> OutcomeNotification.forRequest(request)).isInstanceOf(IllegalStateException.class);
    }

    @Test void outcomeSnapshotAndPersonalSeenStateContainNoRequestNoteOrCandidate() {
        var request = mock(ServiceRequest.class);
        UUID id=UUID.randomUUID(), org=UUID.randomUUID(), user=UUID.randomUUID();
        Instant date=Instant.parse("2026-11-14T10:00:00Z");
        when(request.getStatus()).thenReturn(RequestStatus.RIFIUTATA);
        when(request.getId()).thenReturn(id);
        when(request.getOrganizationId()).thenReturn(org);
        when(request.getResolvedAt()).thenReturn(date);
        when(request.getRejectionReason()).thenReturn("Nessuna soluzione disponibile");
        var notification=OutcomeNotification.forRequest(request);
        assertThat(notification.getRequestId()).isEqualTo(id);
        assertThat(notification.getOrganizationId()).isEqualTo(org);
        assertThat(notification.getOutcome()).isEqualTo(RequestStatus.RIFIUTATA);
        assertThat(notification.getCreatedAt()).isEqualTo(date);
        assertThat(notification.getRejectionReason()).isEqualTo("Nessuna soluzione disponibile");
        assertThat(notification.isUnseenBy(user)).isTrue();
        notification.markSeenBy(user); notification.markSeenBy(user);
        assertThat(notification.isUnseenBy(user)).isFalse();
        assertThat(notification.isUnseenBy(UUID.randomUUID())).isTrue();
        assertThatThrownBy(() -> notification.markSeenBy(null)).isInstanceOf(NullPointerException.class);
        verify(request,never()).getNote();
        verify(request,never()).getProposals();
    }
}
