package picus.identity.infrastructure;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ActiveAccountSessionTests {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserAccountRepository userAccounts;

    @Test
    void revokingAccountInvalidatesExistingSession() throws Exception {

        // 1. Mario effettua il login.
        MvcResult login = mockMvc.perform(
                formLogin()
                    .user("operatore-banco")
                    .password("picus-demo"))
            .andExpect(authenticated())
            .andReturn();

        MockHttpSession session =
            (MockHttpSession) login.getRequest().getSession();

        // 2. L'amministratore revoca il suo account.
        UserAccount account = userAccounts
            .findByUsernameOrEmail("operatore-banco")
            .orElseThrow();

        account.revoke("amministratore-account", java.time.Instant.now());
        userAccounts.save(account);

        // 3. Mario prova a utilizzare la sessione precedente.
        mockMvc.perform(get("/banco").session(session))
            .andExpect(redirectedUrl("/login?revoked"))
            .andExpect(unauthenticated());
    }
}