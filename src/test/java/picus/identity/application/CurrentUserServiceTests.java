package picus.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import picus.identity.api.CurrentUser;
import picus.identity.api.OperatorType;
import picus.identity.api.UserRole;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

@ExtendWith(MockitoExtension.class)
class CurrentUserServiceTests {

    private static final UUID ORGANIZATION = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Mock
    UserAccountRepository userAccounts;

    @Mock
    picus.identity.domain.OperatorProfileRepository operatorProfiles;

    @InjectMocks
    CurrentUserService service;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatedOperatoreOptHasRoleAndOrganization() {
        authenticateAs("operatore-opt");
        when(userAccounts.findByUsernameOrEmail("operatore-opt")).thenReturn(Optional.of(
                new UserAccount("operatore-opt", "opt@example.org", "{bcrypt}hash", Role.OPERATORE_OPT, ORGANIZATION, false)));

        CurrentUser user = service.currentUser();

        assertThat(user.username()).isEqualTo("operatore-opt");
        assertThat(user.role()).isEqualTo(UserRole.OPERATORE_OPT);
        assertThat(user.organizationId()).isEqualTo(ORGANIZATION);
    }

    @Test
    void authenticatedOperatoreBancoHasNoOrganization() {
        authenticateAs("operatore-banco");
        when(userAccounts.findByUsernameOrEmail("operatore-banco")).thenReturn(Optional.of(
                new UserAccount("operatore-banco", "banco@example.org", "{bcrypt}hash", Role.OPERATORE_BANCO, null, false)));

        CurrentUser user = service.currentUser();

        assertThat(user.role()).isEqualTo(UserRole.OPERATORE_BANCO);
        assertThat(user.organizationId()).isNull();
    }

    @Test
    void withoutAuthenticationThrows() {
        assertThatThrownBy(() -> service.currentUser())
                .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }

    @Test
    void anonymousTokenThrows() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anonymousUser", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));

        assertThatThrownBy(() -> service.currentUser())
                .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }

    @Test
    void everyDomainRoleMapsToApiUserRoleWithSameName() {
        assertThat(Role.values()).hasSameSizeAs(UserRole.values());
        Arrays.stream(Role.values())
                .forEach(role -> assertThat(UserRole.valueOf(role.name())).isNotNull());
    }

    @Test
    void currentOperatorReturnsDisplayNameAndStructuredTypeForPaidOperator() {
        UUID opId = UUID.randomUUID();
        authenticateAs("op-esterno");
        UserAccount op = new UserAccount("op-esterno", "op@example.org", "{bcrypt}h", Role.OPERATORE_PAGATO_DAL_BANCO, null, false);
        org.springframework.test.util.ReflectionTestUtils.setField(op, "id", opId);

        when(userAccounts.findByUsernameOrEmail("op-esterno")).thenReturn(Optional.of(op));
        when(operatorProfiles.findById(opId))
                .thenReturn(Optional.of(new picus.identity.domain.OperatorProfile(opId, picus.identity.domain.OperatorType.ESTERNO, "Mario Rossi", "12345")));

        var currentOp = service.currentOperator();

        assertThat(currentOp).isPresent();
        assertThat(currentOp.get().id()).isEqualTo(opId);
        assertThat(currentOp.get().username()).isEqualTo("op-esterno");
        assertThat(currentOp.get().displayName()).isEqualTo("Mario Rossi");
        assertThat(currentOp.get().operatorType()).isEqualTo("Esterno sul territorio");
        assertThat(currentOp.get().type()).isEqualTo(OperatorType.ESTERNO);
        assertThat(currentOp.get().active()).isTrue();
    }

    @Test
    void currentOperatorFallsBackToUsernameAndInternoWithoutProfile() {
        UUID opId = UUID.randomUUID();
        authenticateAs("op-senza-profilo");
        UserAccount op = new UserAccount("op-senza-profilo", "op@example.org", "{bcrypt}h", Role.OPERATORE_PAGATO_DAL_BANCO, null, false);
        org.springframework.test.util.ReflectionTestUtils.setField(op, "id", opId);

        when(userAccounts.findByUsernameOrEmail("op-senza-profilo")).thenReturn(Optional.of(op));
        when(operatorProfiles.findById(opId)).thenReturn(Optional.empty());

        var currentOp = service.currentOperator();

        assertThat(currentOp).isPresent();
        assertThat(currentOp.get().displayName()).isEqualTo("op-senza-profilo");
        assertThat(currentOp.get().operatorType()).isEqualTo("Interno");
        assertThat(currentOp.get().type()).isEqualTo(OperatorType.INTERNO);
    }

    @Test
    void currentOperatorReturnsEmptyForOtherRoles() {
        authenticateAs("operatore-banco");
        when(userAccounts.findByUsernameOrEmail("operatore-banco")).thenReturn(Optional.of(
                new UserAccount("operatore-banco", "banco@example.org", "{bcrypt}hash", Role.OPERATORE_BANCO, null, false)));

        assertThat(service.currentOperator()).isEmpty();
        verifyNoInteractions(operatorProfiles);
    }

    @Test
    void findActiveOperatorsReturnsOnlyActiveOperatorsWithStructuredType() {
        UUID op1Id = UUID.randomUUID();
        UserAccount op1 = new UserAccount("op-attivo", "op1@example.org", "{bcrypt}h", Role.OPERATORE_PAGATO_DAL_BANCO, null, false);
        org.springframework.test.util.ReflectionTestUtils.setField(op1, "id", op1Id);

        UserAccount op2 = new UserAccount("op-inattivo", "op2@example.org", "{bcrypt}h", Role.OPERATORE_PAGATO_DAL_BANCO, null, false);
        op2.revoke("admin", java.time.Instant.now());

        when(userAccounts.findByRoleInOrderByUsernameAsc(List.of(Role.OPERATORE_PAGATO_DAL_BANCO)))
                .thenReturn(List.of(op1, op2));
        when(operatorProfiles.findById(op1Id))
                .thenReturn(Optional.of(new picus.identity.domain.OperatorProfile(op1Id, picus.identity.domain.OperatorType.ESTERNO, "Mario Rossi", "12345")));

        var result = service.findActiveOperators();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(op1Id);
        assertThat(result.get(0).username()).isEqualTo("op-attivo");
        assertThat(result.get(0).displayName()).isEqualTo("Mario Rossi");
        assertThat(result.get(0).operatorType()).isEqualTo("Esterno sul territorio");
        assertThat(result.get(0).type()).isEqualTo(OperatorType.ESTERNO);
        assertThat(result.get(0).active()).isTrue();
    }

    @Test
    void operatorContactUsesProfileNameTypeEmailAndPhone() {
        actAsBanco();
        UUID id = UUID.randomUUID();
        UserAccount op = new UserAccount("op-contatto", "contatto@example.org", "{bcrypt}h", Role.OPERATORE_PAGATO_DAL_BANCO, null, false);
        org.springframework.test.util.ReflectionTestUtils.setField(op, "id", id);
        when(userAccounts.findById(id)).thenReturn(Optional.of(op));
        when(operatorProfiles.findById(id))
                .thenReturn(Optional.of(new picus.identity.domain.OperatorProfile(id, picus.identity.domain.OperatorType.ESTERNO, "Mario Rossi", "081 111 2222")));

        var contact = service.findOperatorContact(id);

        assertThat(contact).isPresent();
        assertThat(contact.get().fullName()).isEqualTo("Mario Rossi");
        assertThat(contact.get().typeLabel()).isEqualTo("Esterno sul territorio");
        assertThat(contact.get().email()).isEqualTo("contatto@example.org");
        assertThat(contact.get().phone()).isEqualTo("081 111 2222");
        assertThat(contact.get().active()).isTrue();
    }

    @Test
    void operatorContactWithoutProfileFallsBackToUsernameAndInterno() {
        actAsBanco();
        UUID id = UUID.randomUUID();
        UserAccount op = new UserAccount("op-senza-profilo", "senza@example.org", "{bcrypt}h", Role.OPERATORE_PAGATO_DAL_BANCO, null, false);
        org.springframework.test.util.ReflectionTestUtils.setField(op, "id", id);
        when(userAccounts.findById(id)).thenReturn(Optional.of(op));
        when(operatorProfiles.findById(id)).thenReturn(Optional.empty());

        var contact = service.findOperatorContact(id);

        assertThat(contact).isPresent();
        assertThat(contact.get().fullName()).isEqualTo("op-senza-profilo");
        assertThat(contact.get().typeLabel()).isEqualTo("Interno");
        assertThat(contact.get().phone()).isNull();
    }

    @Test
    void operatorContactIsEmptyForAnotherRole() {
        actAsBanco();
        UUID id = UUID.randomUUID();
        UserAccount opt = new UserAccount("operatore-opt", "opt@example.org", "{bcrypt}h", Role.OPERATORE_OPT, ORGANIZATION, false);
        when(userAccounts.findById(id)).thenReturn(Optional.of(opt));

        assertThat(service.findOperatorContact(id)).isEmpty();
    }

    @Test
    void operatorContactIsEmptyForNullId() {
        assertThat(service.findOperatorContact(null)).isEmpty();
    }

    @Test
    void operatorContactIsDeniedToRolesOtherThanBanco() {
        authenticateAs("operatore-opt");
        when(userAccounts.findByUsernameOrEmail("operatore-opt")).thenReturn(Optional.of(
                new UserAccount("operatore-opt", "opt@example.org", "{bcrypt}hash", Role.OPERATORE_OPT, ORGANIZATION, false)));

        assertThatThrownBy(() -> service.findOperatorContact(UUID.randomUUID()))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
    }

    private void actAsBanco() {
        authenticateAs("operatore-banco");
        when(userAccounts.findByUsernameOrEmail("operatore-banco")).thenReturn(Optional.of(
                new UserAccount("operatore-banco", "banco@example.org", "{bcrypt}hash", Role.OPERATORE_BANCO, null, false)));
    }

    private void authenticateAs(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(username, null, List.of()));
    }
}
