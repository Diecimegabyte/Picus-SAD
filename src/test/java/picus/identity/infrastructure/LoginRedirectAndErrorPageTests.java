package picus.identity.infrastructure;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Dopo l'accesso non si finisce più su una pagina 404 (#149) e gli errori hanno una pagina di PICUS.
 *
 * <p>Prima il login riportava all'ultimo indirizzo chiesto senza accesso, anche se era una richiesta automatica del
 * browser (Chrome con gli strumenti per sviluppatori chiede {@code /.well-known/...}) o {@code /error}.
 */
@SpringBootTest
@AutoConfigureMockMvc
class LoginRedirectAndErrorPageTests {

    @Autowired
    MockMvc mockMvc;

    @Test
    void browserProbeBeforeLoginIsNotTheDestinationAfterLogin() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(get("/.well-known/appspecific/com.chrome.devtools.json").session(session));

        mockMvc.perform(login("operatore-opt", session))
            .andExpect(redirectedUrl("/opt"));
    }

    @Test
    void errorPageBeforeLoginIsNotTheDestinationAfterLogin() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(get("/error").session(session));

        mockMvc.perform(login("operatore-banco", session))
            .andExpect(redirectedUrl("/banco"));
    }

    @Test
    void areaPageAskedBeforeLoginIsStillTheDestination() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(get("/opt/requests").session(session)).andExpect(status().is3xxRedirection());

        mockMvc.perform(login("operatore-opt", session))
            .andExpect(redirectedUrl("http://localhost/opt/requests?continue"));
    }

    @Test
    void notFoundShowsThePicusErrorPage() throws Exception {
        mockMvc.perform(get("/error").accept(MediaType.TEXT_HTML)
                .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 404)
                .requestAttr(RequestDispatcher.ERROR_REQUEST_URI, "/pagina-inesistente"))
            .andExpect(status().isNotFound())
            .andExpect(content().string(containsString("Pagina non trovata")))
            .andExpect(content().string(containsString("Vai alla pagina iniziale")))
            .andExpect(content().string(not(containsString("Whitelabel"))));
    }

    @Test
    void serverErrorShowsNoTechnicalDetails() throws Exception {
        mockMvc.perform(get("/error").accept(MediaType.TEXT_HTML)
                .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 500)
                .requestAttr(RequestDispatcher.ERROR_EXCEPTION, new IllegalStateException("dettaglio interno")))
            .andExpect(status().isInternalServerError())
            .andExpect(content().string(containsString("Si è verificato un errore")))
            .andExpect(content().string(not(containsString("dettaglio interno"))));
    }

    /** Accesso nella stessa sessione della richiesta fatta prima: è lì che Spring Security salva la destinazione. */
    private static MockHttpServletRequestBuilder login(String username, MockHttpSession session) {
        return post("/login").param("username", username).param("password", "picus-demo").with(csrf()).session(session);
    }
}
