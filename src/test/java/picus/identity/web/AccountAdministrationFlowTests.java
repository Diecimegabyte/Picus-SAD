package picus.identity.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

/**
 * Percorso completo di US-01 dalle pagine dell'Amministratore Account: creazione, primo accesso,
 * modifica, revoca e rifiuto degli altri ruoli (criteri 1-5, QS-02).
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:account-administration-flow")
@AutoConfigureMockMvc
@Transactional
class AccountAdministrationFlowTests {

    private static final String PASSWORD = "password-iniziale-lunga";

    @Autowired MockMvc mvc;
    @Autowired UserAccountRepository userAccounts;
    @Autowired picus.organizations.api.OrganizationQueryService organizationQueries;

    private static RequestPostProcessor admin() {
        return user("amministratore-account").roles("AMMINISTRATORE_ACCOUNT");
    }

    private static MockHttpServletRequestBuilder newOptRequest(String username) {
        return post("/admin/accounts/opt")
                .param("username", username)
                .param("email", username + "@example.org")
                .param("initialPassword", PASSWORD)
                .param("confirmPassword", PASSWORD)
                .param("name", "Cooperativa " + username)
                .param("municipalityCode", "063049")
                .param("address", "Via Roma 10")
                .param("taxCode", "DEMO123")
                .param("contactPerson", "Mario Rossi")
                .with(csrf());
    }

    private UserAccount account(String username) {
        return userAccounts.findByUsernameOrEmail(username).orElseThrow();
    }

    @Test
    void adminCreatesOptAccountAndUserMustChangePasswordAtFirstLogin() throws Exception {
        mvc.perform(newOptRequest("coop-alfa").with(admin()))
                .andExpect(redirectedUrl("/admin"));

        mvc.perform(get("/admin").with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("coop-alfa")))
                .andExpect(content().string(containsString("Cooperativa coop-alfa")));

        MockHttpSession session = (MockHttpSession) mvc.perform(formLogin().user("coop-alfa").password(PASSWORD))
                .andExpect(authenticated())
                .andReturn().getRequest().getSession();
        mvc.perform(get("/opt").session(session))
                .andExpect(redirectedUrl("/account/password"));
    }

    @Test
    void adminCreatesOperatorAccount() throws Exception {
        mvc.perform(post("/admin/accounts/operator")
                        .param("username", "anna-bianchi")
                        .param("email", "anna@example.org")
                        .param("initialPassword", PASSWORD)
                        .param("confirmPassword", PASSWORD)
                        .param("type", "INTERNO")
                        .param("fullName", "Anna Bianchi")
                        .param("phone", "081 000")
                        .with(csrf()).with(admin()))
                .andExpect(redirectedUrl("/admin"));

        assertThat(account("anna-bianchi").getRole()).isEqualTo(Role.OPERATORE_PAGATO_DAL_BANCO);
        mvc.perform(get("/admin").with(admin()))
                .andExpect(content().string(containsString("Anna Bianchi")));
    }

    @Test
    void mismatchedPasswordsShowAnErrorAndCreateNothing() throws Exception {
        mvc.perform(newOptRequest("coop-errata").param("confirmPassword", "altra-password-lunga").with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Le due password non coincidono")));

        assertThat(userAccounts.existsByUsername("coop-errata")).isFalse();
    }

    @Test
    void duplicateUsernameShowsAnError() throws Exception {
        mvc.perform(newOptRequest("operatore-opt").with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("già in uso")));
    }

    @Test
    void adminEditsOptEmailAndRegistry() throws Exception {
        mvc.perform(newOptRequest("coop-beta").with(admin()));
        UserAccount created = account("coop-beta");

        mvc.perform(post("/admin/accounts/{id}", created.getId())
                        .param("email", "nuova@example.org").with(csrf()).with(admin()))
                .andExpect(redirectedUrl("/admin"));
        mvc.perform(post("/admin/organizations/{id}", created.getOrganizationId())
                        .param("version", "0")
                        .param("name", "Cooperativa Beta Rinominata")
                        .param("municipalityCode", "061022")
                        .param("address", "Via Verdi 1")
                        .param("taxCode", "NUOVO456")
                        .param("contactPerson", "Lucia Neri")
                        .param("category", " Protezione Civile ")
                        .with(csrf()).with(admin()))
                .andExpect(redirectedUrl("/admin?optUpdated"));

        assertThat(account("coop-beta").getEmail()).isEqualTo("nuova@example.org");
        assertThat(organizationQueries.findAllOpts())
                .filteredOn(opt -> opt.id().equals(created.getOrganizationId()))
                .extracting(opt -> opt.category())
                .containsExactly("Protezione Civile");
        mvc.perform(get("/admin").with(admin()))
                .andExpect(content().string(containsString("Cooperativa Beta Rinominata")))
                .andExpect(content().string(containsString("Modificato da amministratore-account")));
        mvc.perform(get("/admin/organizations/{id}/edit", created.getOrganizationId()).with(admin()))
                .andExpect(content().string(containsString("Ultima modifica: <span>amministratore-account</span>")));
    }

    @Test
    void revokedUserIsLoggedOutAndCannotLogInAgain() throws Exception {
        mvc.perform(newOptRequest("coop-gamma").with(admin()));
        UserAccount created = account("coop-gamma");
        MockHttpSession session = (MockHttpSession) mvc.perform(formLogin().user("coop-gamma").password(PASSWORD))
                .andExpect(authenticated())
                .andReturn().getRequest().getSession();

        mvc.perform(post("/admin/accounts/{id}/revoke", created.getId()).with(csrf()).with(admin()))
                .andExpect(redirectedUrl("/admin"));

        mvc.perform(get("/account/password").session(session))
                .andExpect(redirectedUrl("/login?revoked"));
        mvc.perform(formLogin().user("coop-gamma").password(PASSWORD))
                .andExpect(unauthenticated());
        mvc.perform(get("/admin").with(admin()))
                .andExpect(content().string(containsString("Revocato da amministratore-account")));
    }

    @Test
    void formsRenderForTheAdministrator() throws Exception {
        UUID operator = account("operatore-pagato-dal-banco").getId();
        UserAccount opt = account("operatore-opt");

        mvc.perform(get("/admin/accounts/new-opt").with(admin()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Ragione sociale")));
        mvc.perform(get("/admin/accounts/new-operator").with(admin()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Esterno sul territorio")));
        mvc.perform(get("/admin/accounts/{id}/edit", operator).with(admin()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Telefono")));
        mvc.perform(get("/admin/accounts/{id}/edit", opt.getId()).with(admin()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Modifica l'anagrafica dell'OPT")));
        mvc.perform(get("/admin/organizations/{id}/edit", opt.getOrganizationId()).with(admin()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Codice fiscale")));
    }

    @Test
    void unknownAccountIsNotFound() throws Exception {
        mvc.perform(get("/admin/accounts/{id}/edit", UUID.randomUUID()).with(admin()))
                .andExpect(status().isNotFound());
        UUID banco = account("operatore-banco").getId();
        mvc.perform(post("/admin/accounts/{id}/revoke", banco).with(csrf()).with(admin()))
                .andExpect(status().isNotFound());
        assertThat(account("operatore-banco").isActive()).isTrue();
    }

    @ParameterizedTest(name = "{0} riceve 403")
    @EnumSource(value = Role.class, names = "AMMINISTRATORE_ACCOUNT", mode = EnumSource.Mode.EXCLUDE)
    void otherRolesAreDenied(Role role) throws Exception {
        RequestPostProcessor other = user("utente").roles(role.name());
        UserAccount target = account("operatore-opt");

        mvc.perform(get("/admin/accounts/new-opt").with(other)).andExpect(status().isForbidden());
        mvc.perform(newOptRequest("intruso").with(other)).andExpect(status().isForbidden());
        mvc.perform(post("/admin/accounts/{id}", target.getId())
                        .param("email", "intruso@example.org").with(csrf()).with(other))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/organizations/{id}", target.getOrganizationId())
                        .param("name", "X").param("municipalityCode", "063049").param("address", "X")
                        .param("taxCode", "X").param("contactPerson", "X").with(csrf()).with(other))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/accounts/{id}/revoke", target.getId()).with(csrf()).with(other))
                .andExpect(status().isForbidden());

        assertThat(userAccounts.existsByUsername("intruso")).isFalse();
        assertThat(account("operatore-opt").isActive()).isTrue();
        assertThat(account("operatore-opt").getEmail()).isEqualTo("operatore-opt@picus.example");
    }
}