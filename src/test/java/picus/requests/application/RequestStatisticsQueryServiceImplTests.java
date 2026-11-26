package picus.requests.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;
import picus.requests.api.OrganizationRequestCountView;
import picus.requests.api.RequestStatisticsQueryService;
import picus.requests.domain.RecipientType;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:request-stats")
@Transactional
class RequestStatisticsQueryServiceImplTests {

    static final Instant FROM = OffsetDateTime.parse("2026-07-01T00:00+02:00").toInstant();
    static final Instant TO = OffsetDateTime.parse("2026-10-01T00:00+02:00").toInstant();
    static final UUID MEASURE = UUID.randomUUID();

    @Autowired RequestStatisticsQueryService service;
    @Autowired ServiceRequestRepository repository;
    @MockitoBean IdentityQueryService identity;

    @Test
    void countsCreatedAndAcceptedPerOrganizationInHalfOpenRange() {
        as(UserRole.OPERATORE_BANCO, null);
        UUID optA = UUID.randomUUID();
        UUID optB = UUID.randomUUID();
        created(optA, FROM.plusSeconds(86_400));
        created(optA, FROM.plusSeconds(2 * 86_400));
        created(optA, FROM.minusSeconds(3600));
        created(optA, TO);
        accepted(created(optA, FROM.plusSeconds(3 * 86_400)), TO.plusSeconds(86_400));
        accepted(created(optB, FROM.minusSeconds(86_400)), FROM.plusSeconds(5 * 86_400));
        rejected(created(optB, FROM.plusSeconds(86_400)));

        assertThat(service.countByOrganization(FROM, TO)).containsExactlyInAnyOrder(
            new OrganizationRequestCountView(optA, 3, 0),
            new OrganizationRequestCountView(optB, 1, 1));
    }

    @Test
    void organizationWithNoRequestsInRangeIsAbsent() {
        as(UserRole.OPERATORE_BANCO, null);
        UUID outside = UUID.randomUUID();
        created(outside, FROM.minusSeconds(86_400));

        assertThat(service.countByOrganization(FROM, TO))
            .noneMatch(view -> view.organizationId().equals(outside));
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = "OPERATORE_BANCO", mode = EnumSource.Mode.EXCLUDE)
    void deniesNonBancoRoles(UserRole role) {
        as(role, UUID.randomUUID());

        assertThatThrownBy(() -> service.countByOrganization(FROM, TO))
            .isInstanceOf(AccessDeniedException.class)
            .hasMessage("Operazione consentita solo all'Operatore del Banco.");
    }

    private void as(UserRole role, UUID organizationId) {
        when(identity.currentUser()).thenReturn(new CurrentUser(UUID.randomUUID(), "utente", role, organizationId));
    }

    private ServiceRequest created(UUID organizationId, Instant createdAt) {
        ServiceRequest request = new ServiceRequest(organizationId, MEASURE, RecipientType.SINGOLO, "Nota");
        ReflectionTestUtils.setField(request, "createdAt", createdAt);
        return repository.save(request);
    }

    private void accepted(ServiceRequest request, Instant resolvedAt) {
        request.takeCharge();
        request.recordAcceptance(request.proposeToProvider(UUID.randomUUID()));
        ReflectionTestUtils.setField(request, "resolvedAt", resolvedAt);
        repository.save(request);
    }

    private void rejected(ServiceRequest request) {
        request.takeCharge();
        request.reject("Motivo di prova");
        ReflectionTestUtils.setField(request, "resolvedAt", FROM.plusSeconds(86_400));
        repository.save(request);
    }
}
