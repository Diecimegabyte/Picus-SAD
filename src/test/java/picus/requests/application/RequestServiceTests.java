package picus.requests.application;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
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
class RequestServiceTests {
    @Mock ServiceRequestRepository repository;
    @Mock IdentityQueryService identity;
    RequestService service;
    UUID org = UUID.randomUUID(), userId = UUID.randomUUID(), id = UUID.randomUUID();

    @BeforeEach void setup() { service = new RequestService(repository, identity, new DemoRequestReferences()); }
    void as(UserRole role, UUID organization) { when(identity.currentUser()).thenReturn(new CurrentUser(userId,"utente",role,organization)); }
    ServiceRequest request() { return new ServiceRequest(org,DemoRequestReferences.MEASURE_ID,RecipientType.NUCLEO,"Nota"); }

    @ParameterizedTest @EnumSource(value=UserRole.class, names="OPERATORE_OPT", mode=EnumSource.Mode.EXCLUDE)
    void nonOptCannotAccessOptUseCases(UserRole role) {
        as(role,null);
        assertThatThrownBy(() -> service.listForOpt()).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.findForOpt(id)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.submitRequest(new SubmitRequestCommand(DemoRequestReferences.MEASURE_ID,RecipientType.SINGOLO,"Nota"))).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(repository);
    }

    @ParameterizedTest @EnumSource(value=UserRole.class, names="OPERATORE_BANCO", mode=EnumSource.Mode.EXCLUDE)
    void nonBancoCannotAccessAnyGlobalUseCase(UserRole role) {
        as(role, role==UserRole.OPERATORE_OPT?org:null);
        assertThatThrownBy(() -> service.listForBanco()).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.findForBanco(id)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.takeCharge(id)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.proposeToProvider(id,DemoRequestReferences.PROVIDER_ID)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.recordProviderRefusal(id,DemoRequestReferences.PROVIDER_ID)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.recordAcceptance(id,DemoRequestReferences.PROVIDER_ID)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.rejectRequest(id,"Motivo")).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(repository);
    }

    @Test void missingOrganizationFailsClosed() {
        as(UserRole.OPERATORE_OPT,null);
        assertThatThrownBy(() -> service.listForOpt()).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(repository);
    }

    @Test void apiCannotSelectAnotherOrganization() {
        as(UserRole.OPERATORE_OPT,org);
        assertThatThrownBy(() -> service.entitiesForOpt(UUID.randomUUID())).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(repository);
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
    }

    @Test void invalidReferencesAreRejectedBeforeSaving() {
        as(UserRole.OPERATORE_OPT,org);
        assertThatThrownBy(() -> service.submitRequest(new SubmitRequestCommand(UUID.randomUUID(),RecipientType.SINGOLO,"Nota"))).isInstanceOf(IllegalArgumentException.class);
        as(UserRole.OPERATORE_BANCO,null);
        assertThatThrownBy(() -> service.proposeToProvider(id,UUID.randomUUID())).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(repository);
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
        assertThat(view.measureId()).isEqualTo(DemoRequestReferences.MEASURE_ID);
        verify(repository,never()).findAllForBanco();
        verify(repository,never()).findByIdForBanco(any());
    }
}
