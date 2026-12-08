package picus.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import java.util.UUID;
import picus.identity.domain.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

@SpringBootTest(properties = {
    "picus.demo.opt-email=team-mailbox@example.org"
})
@AutoConfigureMockMvc
class DatabaseLoginTests {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserAccountRepository userAccounts;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    DemoUsersInitializer initializer;

    @Test
    void loginWithUsername() throws Exception {
        mockMvc.perform(formLogin().user("operatore-opt").password("picus-demo"))
            .andExpect(authenticated().withUsername("operatore-opt"));
    }

    @Test
    void loginWithEmailUsesCanonicalUsername() throws Exception {
        mockMvc.perform(formLogin().user("operatore-banco@picus.example").password("picus-demo"))
            .andExpect(authenticated().withUsername("operatore-banco"));
    }

    @Test
    void loginWithUpperCaseEmailIsAccepted() throws Exception {
        mockMvc.perform(formLogin().user("OPERATORE-BANCO@PICUS.EXAMPLE").password("picus-demo"))
            .andExpect(authenticated().withUsername("operatore-banco"));
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mockMvc.perform(formLogin().user("operatore-opt").password("sbagliata"))
            .andExpect(unauthenticated());
    }

    @Test
    void unknownUserIsRejected() throws Exception {
        mockMvc.perform(formLogin().user("nessuno").password("picus-demo"))
            .andExpect(unauthenticated());
    }

    @Test
    void demoPasswordIsStoredHashed() {
        UserAccount account = userAccounts.findByUsernameOrEmail("operatore-opt").orElseThrow();

        assertThat(account.getPasswordHash()).isNotEqualTo("picus-demo");
        assertThat(account.getPasswordHash()).startsWith("{bcrypt}");
        assertThat(passwordEncoder.matches("picus-demo", account.getPasswordHash())).isTrue();
    }

    @Test
    void optDemoEmailUsesConfiguredAddressAndOtherDemoAccountsStayFictional() {
        UserAccount account = userAccounts.findByUsernameOrEmail("amministratore-account").orElseThrow();
        UserAccount operator = userAccounts.findByUsernameOrEmail("operatore-banco").orElseThrow();
        UserAccount opt = userAccounts.findByUsernameOrEmail("operatore-opt").orElseThrow();
        UserAccount secondOpt = userAccounts.findByUsernameOrEmail("operatore-opt-2").orElseThrow();

        assertThat(account.getEmail()).isEqualTo("amministratore-account@picus.example");
        assertThat(operator.getEmail()).isEqualTo("operatore-banco@picus.example");
        assertThat(opt.getEmail()).isEqualTo("team-mailbox@example.org");
        assertThat(secondOpt.getEmail()).isEqualTo("operatore-opt-2@picus.example");
    }

    @Test
    void initializerCanRunAgainWithoutDuplicates() {
        initializer.run(null);

        assertThat(userAccounts.existsByUsername("operatore-opt")).isTrue();
    }

    @Test
    void twoOperatoriOptBelongToDifferentOrganizations() {
        UserAccount alpha = userAccounts.findByUsernameOrEmail("operatore-opt").orElseThrow();
        UserAccount beta = userAccounts.findByUsernameOrEmail("operatore-opt-2").orElseThrow();

        assertThat(alpha.getOrganizationId()).isEqualTo(DemoUsersInitializer.OPT_ALPHA_ID);
        assertThat(beta.getOrganizationId()).isEqualTo(DemoUsersInitializer.OPT_BETA_ID);
    }
    @Test
void deactivatedAccountCannotLogin() throws Exception {
    String username = "revoked-" + UUID.randomUUID();

    UserAccount account = new UserAccount(
        username,
        username + "@picus.example",
        passwordEncoder.encode("test-password"),
        Role.OPERATORE_BANCO,
        null,
        false
    );

    // Disattiviamo l'account prima di salvarlo.
    account.revoke("amministratore-account", java.time.Instant.now());

    userAccounts.save(account);

    // L'account disattivato non deve poter effettuare il login.
    mockMvc.perform(formLogin()
            .user(username)
            .password("test-password"))
        .andExpect(unauthenticated());
}
}
