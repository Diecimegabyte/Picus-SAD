package picus.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import picus.identity.application.PasswordService;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

/**
 * Verifica il flusso completo di bootstrap del primo Amministratore Account fuori dal profilo
 * {@code demo}: creazione all'avvio, primo login con obbligo cambio password e riavvio idempotente.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("default")
@TestPropertySource(properties = {
        "picus.security.bootstrap-admin.username=primo-admin",
        "picus.security.bootstrap-admin.email=primo-admin@picus.example",
        "picus.security.bootstrap-admin.password=PasswordIniziale123!"
})
class BootstrapAdminFlowTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository userAccounts;

    @Autowired
    private PasswordService passwordService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private BootstrapAdminInitializer bootstrapAdminInitializer;

    @Test
    void createsFirstAdminForcesPasswordChangeAndRemainsIdempotentOnRestart() throws Exception {
        UserAccount initial = userAccounts.findByUsernameOrEmail("primo-admin").orElseThrow();
        assertThat(initial.getRole()).isEqualTo(Role.AMMINISTRATORE_ACCOUNT);
        assertThat(initial.isPasswordChangeRequired()).isTrue();

        // 1. Login con credenziali di bootstrap: l'accesso a /admin rimanda a /account/password.
        MvcResult firstLogin = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "primo-admin")
                        .param("password", "PasswordIniziale123!"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        MockHttpSession firstSession = (MockHttpSession) firstLogin.getRequest().getSession(false);
        assertThat(firstSession).isNotNull();

        mockMvc.perform(get("/admin").session(firstSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/account/password"));

        // 2. Cambio password secondo ADR-005 e nuovo accesso all'area amministrativa.
        passwordService.changePassword("primo-admin", "PasswordIniziale123!", "NuovaPasswordSicura456!");
        UserAccount updated = userAccounts.findByUsernameOrEmail("primo-admin").orElseThrow();
        assertThat(updated.isPasswordChangeRequired()).isFalse();

        MvcResult secondLogin = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "primo-admin")
                        .param("password", "NuovaPasswordSicura456!"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        MockHttpSession secondSession = (MockHttpSession) secondLogin.getRequest().getSession(false);
        assertThat(secondSession).isNotNull();

        mockMvc.perform(get("/admin").session(secondSession))
                .andExpect(status().isOk());

        // 3. Riavvio simulato (anche con configurazione parziale residua): nessun duplicato e password conservata.
        bootstrapAdminInitializer.run(new DefaultApplicationArguments());
        BootstrapAdminInitializer restartWithPartialConfig = new BootstrapAdminInitializer(
                userAccounts, passwordEncoder, "primo-admin", "", "");
        restartWithPartialConfig.run(new DefaultApplicationArguments());

        List<UserAccount> admins = userAccounts.findByRoleInOrderByUsernameAsc(List.of(Role.AMMINISTRATORE_ACCOUNT));
        assertThat(admins).hasSize(1);
        assertThat(admins.getFirst().isPasswordChangeRequired()).isFalse();
    }
}