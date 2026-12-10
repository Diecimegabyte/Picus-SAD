package picus.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.web.ServerProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** Con HTTPS obbligatorio ogni richiesta HTTP viene rimandata a HTTPS, con HSTS e cookie Secure (#157). */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "PICUS_REQUIRE_HTTPS=true",
    "picus.base-url=https://picus.example"
})
class HttpsRedirectFlowTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ServerProperties server;

    @Test
    void httpRequestsAreRedirectedToHttps() throws Exception {
        mvc.perform(get("http://localhost/login"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("https://localhost/login"));
        mvc.perform(get("http://localhost/banco?quarter=2026-Q4"))
                .andExpect(redirectedUrl("https://localhost/banco?quarter=2026-Q4"));
    }

    @Test
    void httpsRequestsAreServedWithHsts() throws Exception {
        mvc.perform(get("https://localhost/login"))
                .andExpect(status().isOk())
                .andExpect(header().string("Strict-Transport-Security", containsString("max-age=31536000")));
    }

    @Test
    void theSessionCookieIsSecureByDefaultWhenHttpsIsRequired() {
        // PICUS_SESSION_COOKIE_SECURE non impostata: vale PICUS_REQUIRE_HTTPS.
        assertThat(server.getServlet().getSession().getCookie().getSecure()).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        "http://picus.example",          // non https
        "https://",                      // senza host
        "https:///password-reset",       // senza host
        "https:picus.example",           // non assoluto con host (URI opaco)
        "//picus.example",               // senza schema
        "https://picus example",         // sintassi non valida
        "https://[::1",                  // sintassi non valida
        "https://utente:segreto@picus.example", // credenziali nell'URL
        "https://picus.example?x=1",     // query: il percorso dei link finirebbe dopo
        "https://picus.example#ancora",  // frammento
        "https://picus.example/"         // barra finale: i link avrebbero //password-reset
    })
    void anInvalidBaseUrlStopsTheStartWhenHttpsIsRequired(String baseUrl) {
        assertThatThrownBy(() -> HttpsConfiguration.requireHttpsBaseUrl(true, baseUrl))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PICUS_BASE_URL");
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://picus.example", "HTTPS://picus.example", "https://picus.example:8443",
        "https://127.0.0.1:8443", "https://picus.example/picus"})
    void aValidHttpsBaseUrlIsAccepted(String baseUrl) {
        assertThatCode(() -> HttpsConfiguration.requireHttpsBaseUrl(true, baseUrl)).doesNotThrowAnyException();
    }

    @Test
    void anyBaseUrlIsAcceptedWhenHttpsIsNotRequired() {
        assertThatCode(() -> HttpsConfiguration.requireHttpsBaseUrl(false, "http://localhost:8081"))
                .doesNotThrowAnyException();
    }
}
