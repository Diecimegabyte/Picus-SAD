package picus.identity.infrastructure;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PasswordChangeFlowTests {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserAccountRepository userAccounts;

    @Autowired
    PasswordEncoder passwordEncoder;

    @BeforeEach
    void createUserWithPasswordChangeRequired() {
        UserAccount account = new UserAccount(
            "nuovo-utente",
            "nuovo-utente@picus.example",
            passwordEncoder.encode("password-iniziale"),
            Role.OPERATORE_BANCO,
            null,
            true);
        account.markAsDemoAccount();
        userAccounts.save(account);
    }

    @Test
    void afterLoginHomeRedirectsToChangePassword() throws Exception {
        MockHttpSession session = login("nuovo-utente", "password-iniziale");

        mockMvc.perform(get("/").session(session))
            .andExpect(redirectedUrl("/account/password"));
    }

    @Test
    void scriptsAndImagesAreNotRedirectedToChangePassword() throws Exception {
        MockHttpSession session = login("nuovo-utente", "password-iniziale");

        mockMvc.perform(get("/js/confirm.js").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/img/campania-solidale.webp").session(session)).andExpect(status().isOk());
    }

    @Test
    void changePasswordPageIsShown() throws Exception {
        MockHttpSession session = login("nuovo-utente", "password-iniziale");

        mockMvc.perform(get("/account/password").session(session))
            .andExpect(status().isOk())
            .andExpect(view().name("identity/change-password"));
    }

    @Test
    void changingPasswordLogsOutAndNewPasswordWorks() throws Exception {
        MockHttpSession session = login("nuovo-utente", "password-iniziale");

        mockMvc.perform(post("/account/password").with(csrf()).session(session)
                        .param("currentPassword", "password-iniziale")
                        .param("newPassword", "nuova-password-lunga")
                        .param("confirmPassword", "nuova-password-lunga"))
                .andExpect(redirectedUrl("/login?passwordChanged"));

        MockHttpSession newSession = login("nuovo-utente", "nuova-password-lunga");
        mockMvc.perform(get("/").session(newSession))
                .andExpect(redirectedUrl("/banco"));
    }

    @Test
    void mismatchedConfirmationStaysOnPageAndOldPasswordStillWorks() throws Exception {
        MockHttpSession session = login("nuovo-utente", "password-iniziale");

        mockMvc.perform(post("/account/password").with(csrf()).session(session)
                .param("currentPassword", "password-iniziale")
                .param("newPassword", "nuova-password-lunga")
                .param("confirmPassword", "altra-password-lunga"))
            .andExpect(status().isOk())
            .andExpect(view().name("identity/change-password"))
            .andExpect(content().string(containsString("Le due password non coincidono")))
            // Le password digitate non devono tornare nell'HTML della pagina con l'errore.
            .andExpect(content().string(not(containsString("password-iniziale"))))
            .andExpect(content().string(not(containsString("nuova-password-lunga"))));

        mockMvc.perform(formLogin().user("nuovo-utente").password("password-iniziale"))
            .andExpect(authenticated());
    }

    @Test
    void demoUserIsNotRedirected() throws Exception {
        MockHttpSession session = login("operatore-opt", "picus-demo");

        mockMvc.perform(get("/").session(session))
                .andExpect(redirectedUrl("/opt"));
    }

    private MockHttpSession login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(formLogin().user(username).password(password))
            .andExpect(authenticated().withUsername(username))
            .andReturn();
        return (MockHttpSession) result.getRequest().getSession();
    }
}
