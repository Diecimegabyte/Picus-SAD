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

    @Test
    void theBaseUrlMustUseHttpsWhenHttpsIsRequired() {
        assertThatThrownBy(() -> HttpsConfiguration.requireHttpsBaseUrl(true, "http://picus.example"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PICUS_BASE_URL");
        assertThatThrownBy(() -> HttpsConfiguration.requireHttpsBaseUrl(true, null))
                .isInstanceOf(IllegalStateException.class);
        assertThatCode(() -> HttpsConfiguration.requireHttpsBaseUrl(true, "HTTPS://picus.example"))
                .doesNotThrowAnyException();
        assertThatCode(() -> HttpsConfiguration.requireHttpsBaseUrl(false, "http://localhost:8081"))
                .doesNotThrowAnyException();
    }
}
