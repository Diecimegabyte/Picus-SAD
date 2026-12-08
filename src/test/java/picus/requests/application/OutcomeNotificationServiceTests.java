package picus.requests.application;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.Instant;
import java.util.List;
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
import picus.identity.api.*;
import picus.requests.domain.*;

@ExtendWith(MockitoExtension.class)
class OutcomeNotificationServiceTests {
    @Mock OutcomeNotificationRepository repository;
    @Mock IdentityQueryService identity;
    OutcomeNotificationService service;
    UUID organization = UUID.randomUUID(), userId = UUID.randomUUID();

    @BeforeEach void setup() { service = new OutcomeNotificationService(repository, identity); }
    void as(UserRole role, UUID org) { when(identity.currentUser()).thenReturn(new CurrentUser(userId,"utente",role,org)); }
    OutcomeNotification notification(UUID id, Instant date) {
        ServiceRequest request = mock(ServiceRequest.class);
        when(request.getId()).thenReturn(id);
        when(request.getOrganizationId()).thenReturn(organization);
        when(request.getStatus()).thenReturn(RequestStatus.ACCETTATA);
        when(request.getResolvedAt()).thenReturn(date);
        return OutcomeNotification.forRequest(request);
    }

    @ParameterizedTest @EnumSource(value=UserRole.class,names="OPERATORE_OPT",mode=EnumSource.Mode.EXCLUDE)
    void otherRolesCannotReadOrMarkOptNotifications(UserRole role) {
        as(role,null);
        assertThatThrownBy(service::listForOpt).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.markSeen(UUID.randomUUID())).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(repository);
    }

    @Test void missingOrganizationFailsClosed() {
        as(UserRole.OPERATORE_OPT,null);
        assertThatThrownBy(service::unseenCountForOpt).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(repository);
    }

    @Test void unseenFirstThenNewestAndOnlyAuthenticatedOrganization() {
        as(UserRole.OPERATORE_OPT,organization);
        var old = notification(UUID.randomUUID(), Instant.parse("2026-11-14T08:00:00Z"));
        var recent = notification(UUID.randomUUID(), Instant.parse("2026-11-14T09:00:00Z"));
        var seen = notification(UUID.randomUUID(), Instant.parse("2026-11-14T10:00:00Z"));
        seen.markSeenBy(userId);
        when(repository.findByOrganizationId(organization)).thenReturn(List.of(old, seen, recent));
        when(repository.countUnseen(organization,userId)).thenReturn(2L);
        var result = service.listForOpt();
        assertThat(result).extracting(OutcomeNotificationView::requestId)
            .containsExactly(recent.getRequestId(), old.getRequestId(), seen.getRequestId());
        assertThat(service.unseenCountForOpt()).isEqualTo(2);
        assertThatThrownBy(result::clear).isInstanceOf(UnsupportedOperationException.class);
        verify(repository).findByOrganizationId(organization);
        verify(repository).countUnseen(organization,userId);
    }

    @Test void markingUsesCurrentUserAndScopedLookup() {
        as(UserRole.OPERATORE_OPT,organization);
        var notification = notification(UUID.randomUUID(), Instant.now());
        when(repository.findLockedByRequestIdAndOrganizationId(notification.getRequestId(),organization)).thenReturn(Optional.of(notification));
        service.markSeen(notification.getRequestId());
        assertThat(notification.isUnseenBy(userId)).isFalse();
        assertThat(notification.isUnseenBy(UUID.randomUUID())).isTrue();
        verify(repository).save(notification);
    }

    @Test void absentOrForeignNotificationIsNotFoundAndNotSaved() {
        as(UserRole.OPERATORE_OPT,organization);
        UUID id=UUID.randomUUID();
        when(repository.findLockedByRequestIdAndOrganizationId(id,organization)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.markSeen(id)).isInstanceOf(RequestNotFoundException.class);
        verify(repository,never()).save(any());
    }
}
