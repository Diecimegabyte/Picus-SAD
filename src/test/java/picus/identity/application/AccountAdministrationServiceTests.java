package picus.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.domain.OperatorProfileRepository;
import picus.identity.domain.OperatorType;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.organizations.application.OptRegistryService;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationView;

/** Gestione manuale degli account da parte dell'Amministratore Account (US-01, QS-02). */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:account-administration")
@Transactional
@WithMockUser(username = "amministratore-account", roles = "AMMINISTRATORE_ACCOUNT")
class AccountAdministrationServiceTests {

    private static final String PASSWORD = "password-iniziale-lunga";

    @Autowired AccountAdministrationService service;
    @Autowired UserAccountRepository userAccounts;
    @Autowired OperatorProfileRepository operatorProfiles;
    @Autowired OrganizationQueryService organizations;
    @Autowired OptRegistryService optRegistry;
    @Autowired PasswordEncoder passwordEncoder;

    private static NewOptAccount newOpt(String username, String email) {
        return new NewOptAccount(username, email, PASSWORD,
            "Cooperativa Demo", "063049", "Via Roma 10", "DEMO123", "Mario Rossi");
    }

    private static NewOperatorAccount newOperator(String username, String email) {
        return new NewOperatorAccount(username, email, PASSWORD, OperatorType.ESTERNO, "Anna Bianchi", "081 000");
    }

    @Test
    void optAccountIsCreatedWithItsRegistry() {
        UUID id = service.createOptAccount(newOpt("Coop-Demo", "Coop@Example.org"));

        UserAccount account = userAccounts.findById(id).orElseThrow();
        assertThat(account.getUsername()).isEqualTo("coop-demo");
        assertThat(account.getEmail()).isEqualTo("coop@example.org");
        assertThat(account.getRole()).isEqualTo(Role.OPERATORE_OPT);
        assertThat(account.isActive()).isTrue();
        assertThat(account.getCreatedBy()).isEqualTo("amministratore-account");
        assertThat(account.getCreatedAt()).isNotNull();

        OrganizationView organization = organizations.findById(account.getOrganizationId()).orElseThrow();
        assertThat(organization.name()).isEqualTo("Cooperativa Demo");
        assertThat(organization.municipality()).isEqualTo("Napoli");
    }

    @Test
    void newAccountMustChangeTheInitialPassword() {
        UUID id = service.createOptAccount(newOpt("coop-demo", "coop@example.org"));

        UserAccount account = userAccounts.findById(id).orElseThrow();
        assertThat(account.isPasswordChangeRequired()).isTrue();
        assertThat(passwordEncoder.matches(PASSWORD, account.getPasswordHash())).isTrue();
        assertThat(account.getPasswordHash()).doesNotContain(PASSWORD);
    }

    @Test
    void operatorAccountIsCreatedWithItsProfile() {
        UUID id = service.createOperatorAccount(newOperator("anna-bianchi", "anna@example.org"));

        ManagedAccount account = service.find(id);
        assertThat(account.role()).isEqualTo(Role.OPERATORE_PAGATO_DAL_BANCO);
        assertThat(account.organizationId()).isNull();
        assertThat(account.operatorType()).isEqualTo(OperatorType.ESTERNO);
        assertThat(account.fullName()).isEqualTo("Anna Bianchi");
        assertThat(account.phone()).isEqualTo("081 000");
        assertThat(account.createdBy()).isEqualTo("amministratore-account");
    }

    @Test
    void duplicateUsernameOrEmailIsRejected() {
        service.createOptAccount(newOpt("coop-demo", "coop@example.org"));

        assertThatThrownBy(() -> service.createOperatorAccount(newOperator("COOP-DEMO", "altra@example.org")))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("username");
        assertThatThrownBy(() -> service.createOperatorAccount(newOperator("altro", "Coop@example.org")))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("email");
    }

    @Test
    void shortInitialPasswordIsRejectedAndNothingIsCreated() {
        int before = service.listAccounts().size();
        NewOptAccount command = new NewOptAccount("coop-demo", "coop@example.org", "corta",
            "Cooperativa Demo", "063049", "Via Roma 10", "DEMO123", "Mario Rossi");

        assertThatThrownBy(() -> service.createOptAccount(command))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(service.listAccounts()).hasSize(before);
    }

    @Test
    void optAccountWithAnUnknownMunicipalityCodeIsRejected() {
        int before = service.listAccounts().size();
        NewOptAccount command = new NewOptAccount("coop-demo", "coop@example.org", PASSWORD,
            "Cooperativa Demo", "999999", "Via Roma 10", "DEMO123", "Mario Rossi");

        assertThatThrownBy(() -> service.createOptAccount(command))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Comune non valido");
        assertThat(service.listAccounts()).hasSize(before);
    }

    @Test
    void optRegistryStoresCodeAndNameOfTheMunicipality() {
        UUID id = service.createOptAccount(newOpt("coop-demo", "coop@example.org"));
        UUID organizationId = userAccounts.findById(id).orElseThrow().getOrganizationId();

        optRegistry.update(organizationId, "Cooperativa Demo", "061022", "Via Verdi 1", "DEMO123", "Mario Rossi");

        OrganizationView organization = organizations.findById(organizationId).orElseThrow();
        assertThat(organization.municipalityCode()).isEqualTo("061022");
        assertThat(organization.municipality()).isEqualTo("Caserta");
    }

    @Test
    void optRegistryRejectsAnUnknownMunicipalityCodeAndKeepsTheOldOne() {
        UUID id = service.createOptAccount(newOpt("coop-demo", "coop@example.org"));
        UUID organizationId = userAccounts.findById(id).orElseThrow().getOrganizationId();

        assertThatThrownBy(() -> optRegistry.update(organizationId, "Cooperativa Demo", "065116x", "Via Verdi 1",
                "DEMO123", "Mario Rossi"))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Comune non valido");

        OrganizationView organization = organizations.findById(organizationId).orElseThrow();
        assertThat(organization.municipalityCode()).isEqualTo("063049");
    }

    @Test
    void listContainsOnlyOptAndPaidOperatorAccounts() {
        service.createOptAccount(newOpt("coop-demo", "coop@example.org"));

        List<ManagedAccount> accounts = service.listAccounts();

        assertThat(accounts).extracting(ManagedAccount::username).contains("coop-demo", "operatore-opt")
            .doesNotContain("operatore-banco", "amministratore-account");
    }

    @Test
    void demoOptAccountsShowTheirRegistry() {
        ManagedAccount demo = service.listAccounts().stream()
            .filter(account -> account.username().equals("operatore-opt")).findFirst().orElseThrow();

        assertThat(demo.organizationName()).isNotBlank();
    }

    @Test
    void operatorAccountCanBeUpdated() {
        UUID id = service.createOperatorAccount(newOperator("anna-bianchi", "anna@example.org"));

        service.updateOperatorAccount(id, "anna.nuova@example.org", OperatorType.INTERNO, "Anna Bianchi Rossi", "333");

        ManagedAccount account = service.find(id);
        assertThat(account.email()).isEqualTo("anna.nuova@example.org");
        assertThat(account.operatorType()).isEqualTo(OperatorType.INTERNO);
        assertThat(account.fullName()).isEqualTo("Anna Bianchi Rossi");
        assertThat(account.phone()).isEqualTo("333");
        assertThat(account.updatedBy()).isEqualTo("amministratore-account");
        assertThat(account.updatedAt()).isNotNull();
    }

    @Test
    void demoOperatorWithoutProfileGetsOneOnUpdate() {
        UUID id = userAccounts.findByUsernameOrEmail("operatore-pagato-dal-banco").orElseThrow().getId();

        service.updateOperatorAccount(id, "operatore-pagato-dal-banco@picus.example", OperatorType.INTERNO,
            "Operatore demo", "000");

        assertThat(operatorProfiles.findById(id)).isPresent();
    }

    @Test
    void optEmailCanBeUpdatedButNotToOneInUse() {
        UUID id = service.createOptAccount(newOpt("coop-demo", "coop@example.org"));

        service.updateOptAccount(id, "nuova@example.org");
        assertThat(service.find(id).email()).isEqualTo("nuova@example.org");

        assertThatThrownBy(() -> service.updateOptAccount(id, "operatore-opt@picus.example"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void revokedAccountIsDisabledAndTracked() {
        UUID id = service.createOptAccount(newOpt("coop-demo", "coop@example.org"));

        service.revoke(id);

        ManagedAccount account = service.find(id);
        assertThat(account.active()).isFalse();
        assertThat(account.revokedBy()).isEqualTo("amministratore-account");
        assertThat(account.revokedAt()).isNotNull();
        assertThat(userAccounts.findById(id)).as("la revoca non cancella l'account").isPresent();
    }

    @Test
    void revokedAccountCannotBeRevokedOrEditedAgain() {
        UUID id = service.createOperatorAccount(newOperator("anna-bianchi", "anna@example.org"));
        service.revoke(id);

        assertThatThrownBy(() -> service.revoke(id)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> service.updateOperatorAccount(id, "anna@example.org", OperatorType.INTERNO,
            "Anna", "081")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void bancoAndAdministratorAccountsAreNotManaged() {
        UUID banco = userAccounts.findByUsernameOrEmail("operatore-banco").orElseThrow().getId();
        UUID admin = userAccounts.findByUsernameOrEmail("amministratore-account").orElseThrow().getId();

        assertThatThrownBy(() -> service.revoke(banco)).isInstanceOf(AccountNotFoundException.class);
        assertThatThrownBy(() -> service.revoke(admin)).isInstanceOf(AccountNotFoundException.class);
        assertThat(userAccounts.findById(banco).orElseThrow().isActive()).isTrue();
    }

    @Test
    void optEditIsRejectedForOperatorAccounts() {
        UUID id = service.createOperatorAccount(newOperator("anna-bianchi", "anna@example.org"));

        assertThatThrownBy(() -> service.updateOptAccount(id, "x@example.org"))
            .isInstanceOf(AccountNotFoundException.class);
    }

    @ParameterizedTest(name = "{0} non gestisce gli account")
    @EnumSource(value = Role.class, names = "AMMINISTRATORE_ACCOUNT", mode = EnumSource.Mode.EXCLUDE)
    void otherRolesCannotManageAccounts(Role role) {
        UUID target = userAccounts.findByUsernameOrEmail("operatore-opt").orElseThrow().getId();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
            "utente", "n/a", List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));

        List<Executable> operations = List.of(
            () -> service.listAccounts(),
            () -> service.find(target),
            () -> service.createOptAccount(newOpt("intruso", "intruso@example.org")),
            () -> service.createOperatorAccount(newOperator("intruso", "intruso@example.org")),
            () -> service.updateOptAccount(target, "intruso@example.org"),
            () -> service.updateOperatorAccount(target, "intruso@example.org", OperatorType.INTERNO, "X", "0"),
            () -> service.revoke(target));

        for (Executable operation : operations) {
            assertThatThrownBy(operation::execute).isInstanceOf(AccessDeniedException.class);
        }
        assertThat(userAccounts.findById(target).orElseThrow().isActive()).isTrue();
        assertThat(userAccounts.existsByUsername("intruso")).isFalse();
    }
}
