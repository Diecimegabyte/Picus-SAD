package picus.shell.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import picus.identity.infrastructure.SecurityConfiguration;

@WebMvcTest(HomeController.class)
@Import(SecurityConfiguration.class)
class HomeControllerTests {

    @Autowired
    MockMvc mockMvc;

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void homeRedirectsAuthenticatedRoleToItsArea() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/opt"));
    }

    @Test
    @WithMockUser
    void homeRedirectsUserWithoutKnownAreaToLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void anonymousVisitorSeesThePublicWelcomePage() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("shell/benvenuto"))
                .andExpect(content().string(containsString("Una rete per chi ha")))
                .andExpect(content().string(containsString("href=\"/login\"")))
                .andExpect(content().string(containsString("href=\"/privacy\"")));
    }

    @Test
    void privacyPageIsPublicAndDescribesTheOnlyCookie() throws Exception {
        mockMvc.perform(get("/privacy"))
                .andExpect(status().isOk())
                .andExpect(view().name("shell/privacy"))
                .andExpect(content().string(containsString("JSESSIONID")))
                .andExpect(content().string(containsString("id=\"operatori\"")))
                .andExpect(content().string(containsString("Informativa provvisoria")))
                // Contenuti dell'art. 13 par. 2 lett. e) e data di aggiornamento (#172).
                .andExpect(content().string(containsString("id=\"obbligo\"")))
                .andExpect(content().string(containsString("Ultimo aggiornamento")));
    }

    @Test
    void welcomePageIsPublicAndReadsNoData() throws Exception {
        mockMvc.perform(get("/benvenuto"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("mappa", new MappaBenvenuto()))
                // Pagina minimale per le OPT: mappa decorativa senza conteggi né collegamenti, nessuno script, nessun dato.
                .andExpect(content().string(containsString("class=\"t2\"")))
                .andExpect(content().string(not(containsString(" OPT</title>"))))
                .andExpect(content().string(not(containsString("data-count"))))
                .andExpect(content().string(containsString("Nessuno deve restare indietro")));
    }

    @Test
    @WithMockUser(roles = "OPERATORE_BANCO")
    void welcomePageStaysReachableAfterLogin() throws Exception {
        mockMvc.perform(get("/benvenuto")).andExpect(status().isOk());
    }

    @Test
    void reservedAreasStillRequireLogin() throws Exception {
        mockMvc.perform(get("/banco"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }
}